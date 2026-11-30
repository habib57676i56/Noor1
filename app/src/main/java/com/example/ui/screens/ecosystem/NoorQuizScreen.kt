package com.example.ui.screens.ecosystem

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.cloud.CompetitionDoc
import com.example.data.cloud.CompetitionEntryDoc
import com.example.data.local.db.CustomQuizQuestionEntity
import com.example.domain.competition.AdminAwardStatus
import com.example.domain.competition.CompetitionCategory
import com.example.domain.competition.CompetitionDifficulty
import com.example.domain.competition.CompetitionTemplate
import com.example.domain.competition.GrandCompetitionEngine
import com.example.domain.competition.GrandCompetitionQuestion
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.NoorScreenHeader
import com.example.ui.components.NoorSectionHeader
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.SemanticError
import com.example.ui.theme.SemanticSuccess
import com.example.viewmodel.EcosystemViewModel
import com.google.firebase.auth.FirebaseAuth

/**
 * NOOR Grand Islamic Competitions Hub & Practice Quiz Arena.
 * Features:
 * 1. Official Super Admin Competitions (live from Firestore) + 5 Elite Scholarly Championships.
 * 2. Strict Pass / Fail grading system with timer, hearts, combo streaks & official certificates.
 * 3. Live Honor Roll Leaderboard & Personal Results synced to Super Admin Control Center.
 * 4. Offline Quick Practice & Kids Quiz tab preserved seamlessly.
 */
@Composable
fun NoorQuizScreen(
    viewModel: EcosystemViewModel,
    onBack: () -> Unit,
    initialCategory: String = "ALL",
    defaultContestantName: String = "",
    defaultCity: String = ""
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current

    val officialCloudCompetitions by viewModel.officialCompetitions.collectAsStateWithLifecycle()
    val leaderboard by viewModel.competitionLeaderboard.collectAsStateWithLifecycle()
    val myEntries by viewModel.myCompetitionEntries.collectAsStateWithLifecycle()
    val submitStatus by viewModel.competitionSubmitStatus.collectAsStateWithLifecycle()

    // 0 = Grand Competitions, 1 = Honor Roll Leaderboard, 2 = My Results, 3 = Local Quick Quiz / Kids
    var activeTab by remember { mutableIntStateOf(if (initialCategory.equals("KIDS", ignoreCase = true)) 3 else 0) }

    // Active Competition Session State
    var activeTemplate by remember { mutableStateOf<CompetitionTemplate?>(null) }
    var activeQuestions by remember { mutableStateOf<List<GrandCompetitionQuestion>>(emptyList()) }
    var activeName by remember { mutableStateOf("") }
    var activePhone by remember { mutableStateOf("") }
    var activeEmail by remember { mutableStateOf("") }
    var activeCity by remember { mutableStateOf("") }

    // Pre-start Registration Dialog
    var pendingRegistration by remember { mutableStateOf<CompetitionTemplate?>(null) }

    val authUser = FirebaseAuth.getInstance().currentUser
    val prefillName = defaultContestantName.ifBlank { authUser?.displayName.orEmpty() }
    val prefillEmail = authUser?.email.orEmpty()
    val prefillCity = defaultCity

    val officialTemplates = remember(officialCloudCompetitions) {
        officialCloudCompetitions.map { doc ->
            CompetitionTemplate(
                id = doc.id,
                titleAr = doc.titleAr,
                titleEn = doc.titleEn.ifBlank { doc.titleAr },
                subtitleAr = doc.subtitleAr,
                subtitleEn = doc.subtitleEn.ifBlank { doc.subtitleAr },
                prizeAr = doc.prizeAr,
                prizeEn = doc.prizeEn.ifBlank { doc.prizeAr },
                category = CompetitionCategory.fromKey(doc.category),
                difficulty = CompetitionDifficulty.fromKey(doc.difficulty),
                questionCount = doc.questionCount.coerceIn(5, 40),
                passThresholdPercent = doc.passThreshold.coerceIn(50, 100),
                secondsPerQuestion = doc.secondsPerQuestion.coerceIn(10, 120),
                maxHearts = doc.maxHearts.coerceIn(1, 5),
                winnersCount = doc.winnersCount.coerceIn(1, 20),
                rankRewards = doc.rankRewards,
                isOfficialCloud = true
            )
        }
    }

    fun launchCompetition(
        template: CompetitionTemplate,
        name: String,
        phone: String,
        email: String,
        city: String
    ) {
        viewModel.clearCompetitionSubmitStatus()
        activeName = name.trim().ifBlank { prefillName.ifBlank { "متسابق نور" } }
        activePhone = phone.trim()
        activeEmail = email.trim().ifBlank { prefillEmail }
        activeCity = city.trim()
        activeTemplate = template
        activeQuestions = GrandCompetitionEngine.buildQuestionSet(
            category = template.category,
            difficulty = template.difficulty,
            count = template.questionCount
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        NoorScreenHeader(
            title = L10n.pick(lang, "مسابقات نور الكبرى 🏆", "NOOR Grand Competitions 🏆"),
            subtitle = L10n.pick(
                lang,
                "أسئلة علمية قوية · نظام نجاح ورسوب صارم · لوحة شرف معتمدة",
                "Scholarly Questions · Strict Pass/Fail · Official Honor Roll"
            ),
            onBack = {
                if (activeTemplate != null) {
                    activeTemplate = null
                    activeQuestions = emptyList()
                } else {
                    onBack()
                }
            }
        )

        // If inside an active Grand Competition session, render the Arena directly
        val runningTemplate = activeTemplate
        if (runningTemplate != null && activeQuestions.isNotEmpty()) {
            GrandCompetitionPlayArena(
                template = runningTemplate,
                questions = activeQuestions,
                contestantName = activeName,
                city = activeCity,
                submitStatus = submitStatus,
                onFinished = { grade ->
                    viewModel.submitGrandCompetitionAttempt(
                        template = runningTemplate,
                        grade = grade,
                        contestantName = activeName,
                        phoneNumber = activePhone,
                        contestantEmail = activeEmail,
                        city = activeCity
                    )
                },
                onRetry = { launchCompetition(runningTemplate, activeName, activePhone, activeEmail, activeCity) },
                onExitArena = {
                    activeTemplate = null
                    activeQuestions = emptyList()
                }
            )
            return@Column
        }

        // Top Navigation Tabs
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val tabs = listOf(
                0 to L10n.pick(lang, "المسابقات الكبرى 🏆", "Competitions 🏆"),
                1 to L10n.pick(lang, "لوحة الشرف 👑 (${leaderboard.size})", "Honor Roll 👑"),
                2 to L10n.pick(lang, "نتائجي 📜 (${myEntries.size})", "My Results 📜"),
                3 to L10n.pick(lang, "تدريب سريع", "Quick Quiz")
            )
            items(tabs) { (idx, label) ->
                LiquidGlassChip(
                    label = label,
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    modifier = Modifier.testTag("comp_tab_$idx")
                )
            }
        }

        when (activeTab) {
            0 -> GrandCompetitionsListTab(
                officialTemplates = officialTemplates,
                onSelectCompetition = { pendingRegistration = it }
            )
            1 -> CompetitionLeaderboardTab(entries = leaderboard)
            2 -> MyCompetitionResultsTab(entries = myEntries, isSignedIn = authUser != null)
            else -> OfflinePracticeQuizTab(viewModel = viewModel, initialCategory = initialCategory)
        }
    }

    // Contestant Registration Dialog (Mandatory Name + Phone + Email) before starting any Grand Competition
    pendingRegistration?.let { tpl ->
        var nameInput by remember(tpl.id) { mutableStateOf(prefillName) }
        var phoneInput by remember(tpl.id) { mutableStateOf(activePhone) }
        var emailInput by remember(tpl.id) { mutableStateOf(activeEmail.ifBlank { prefillEmail }) }
        var cityInput by remember(tpl.id) { mutableStateOf(prefillCity) }
        var validationError by remember(tpl.id) { mutableStateOf<String?>(null) }
        val resolvedRewards = remember(tpl.id, tpl.winnersCount, tpl.rankRewards, tpl.prizeAr) {
            GrandCompetitionEngine.resolveRankRewards(
                winnersCount = tpl.winnersCount,
                customRewards = tpl.rankRewards,
                fallbackPrize = tpl.prizeAr
            )
        }
        AlertDialog(
            onDismissRequest = { pendingRegistration = null },
            title = {
                Text(
                    text = L10n.pick(lang, "التسجيل في المسابقة 🏆", "Competition Registration 🏆"),
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = L10n.pick(lang, tpl.titleAr, tpl.titleEn),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = GoldPrimary
                    )
                    // Strict Rules Summary Box
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(GoldPrimary.copy(alpha = 0.12f))
                            .border(1.dp, GoldPrimary.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            L10n.pick(lang, "• عدد الأسئلة: ${tpl.questionCount} سؤال علمي قوي", "• Questions: ${tpl.questionCount} scholarly questions"),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            L10n.pick(lang, "• شرط النجاح الصارم: ${tpl.passThresholdPercent}٪ فأعلى (أقل من ذلك = راسب ❌)", "• Pass Mark: ${tpl.passThresholdPercent}%+ (below = FAILED ❌)"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = SemanticSuccess
                        )
                        Text(
                            L10n.pick(lang, "• المؤقت: ${tpl.secondsPerQuestion} ثانية لكل سؤال · القلوب: ${tpl.maxHearts} (نفادها = رسوب فوري)", "• Timer: ${tpl.secondsPerQuestion}s/Q · Hearts: ${tpl.maxHearts} (0 hearts = instant fail)"),
                            style = MaterialTheme.typography.labelMedium,
                            color = SemanticError
                        )
                    }

                    // Winner Ranks & Rewards Preview Box
                    if (resolvedRewards.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(EmeraldPrimary.copy(alpha = 0.12f))
                                .border(1.dp, EmeraldPrimary.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = L10n.pick(lang, "🎁 مكافآت الفائزين (${tpl.winnersCount} رتب):", "🎁 Winner Rewards (${tpl.winnersCount} ranks):"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = GoldPrimary
                            )
                            resolvedRewards.forEachIndexed { idx, rewardText ->
                                Text(
                                    text = "${GrandCompetitionEngine.formatRankLabelAr(idx + 1)}: $rewardText",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = {
                            nameInput = it
                            validationError = null
                        },
                        singleLine = true,
                        label = { Text(L10n.pick(lang, "الاسم الكامل للمتسابق *", "Contestant Full Name *")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("comp_reg_name_input")
                    )
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = {
                            phoneInput = it.take(32)
                            validationError = null
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        label = { Text(L10n.pick(lang, "رقم الهاتف (مع رمز الدولة) *", "Phone Number (with country code) *")) },
                        placeholder = { Text("+963 9XX XXX XXX") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("comp_reg_phone_input")
                    )
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = {
                            emailInput = it.take(254)
                            validationError = null
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        label = { Text(L10n.pick(lang, "البريد الإلكتروني للتواصل *", "Email Address *")) },
                        placeholder = { Text("name@example.com") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("comp_reg_email_input")
                    )
                    OutlinedTextField(
                        value = cityInput,
                        onValueChange = { cityInput = it },
                        singleLine = true,
                        label = { Text(L10n.pick(lang, "المدينة / البلد (اختياري)", "City / Country (Optional)")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("comp_reg_city_input")
                    )
                    validationError?.let { err ->
                        Text(
                            text = "⚠️ $err",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = SemanticError,
                            modifier = Modifier.testTag("comp_reg_error_text")
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val err = GrandCompetitionEngine.validateContestantRegistration(
                            fullName = nameInput,
                            phoneNumber = phoneInput,
                            email = emailInput
                        )
                        if (err != null) {
                            validationError = err
                        } else {
                            val chosen = tpl
                            pendingRegistration = null
                            launchCompetition(chosen, nameInput, phoneInput, emailInput, cityInput)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                    modifier = Modifier.testTag("comp_reg_start_button")
                ) {
                    Text(L10n.pick(lang, "تأكيد التسجيل والبدء 🏆", "Register & Start 🏆"), fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRegistration = null }) {
                    Text(L10n.pick(lang, "إلغاء", "Cancel"))
                }
            }
        )
    }
}

@Composable
private fun GrandCompetitionsListTab(
    officialTemplates: List<CompetitionTemplate>,
    onSelectCompetition: (CompetitionTemplate) -> Unit
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("grand_competitions_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF0E3A2B), Color(0xFF0A241C), Color(0xFF1A2F23)))
                    )
                    .border(1.3.dp, GoldPrimary.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = L10n.pick(lang, "ساحة مسابقات نور الكبرى", "NOOR Grand Competitions Arena"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = GoldPrimary
                        )
                    }
                    Text(
                        text = L10n.pick(
                            lang,
                            "تحدّ نفسك بأقوى الأسئلة الشرعية في القرآن والمتشابهات والصحيحين والفقه والسيرة بنظام نجاح ورسوب فوري وتوثيق مباشر لنتائجك لدى إدارة نور ولوحة الشرف.",
                            "Challenge yourself with deep scholarly questions in Quran, Sahihain, Fiqh & Seerah with strict Pass/Fail grading and live Honor Roll submission."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }
        }

        if (officialTemplates.isNotEmpty()) {
            item {
                NoorSectionHeader(
                    title = L10n.pick(lang, "مسابقات رسمية من الإدارة ⭐", "Official Admin Competitions ⭐")
                )
            }
            items(officialTemplates, key = { it.id }) { tpl ->
                CompetitionCard(template = tpl, onStart = { onSelectCompetition(tpl) })
            }
        }

        item {
            NoorSectionHeader(
                title = L10n.pick(lang, "بطولات نور الكبرى المدمجة 🏆", "Built-in Elite Championships 🏆")
            )
        }
        items(GrandCompetitionEngine.builtInCompetitions, key = { it.id }) { tpl ->
            CompetitionCard(template = tpl, onStart = { onSelectCompetition(tpl) })
        }
    }
}

@Composable
private fun CompetitionCard(
    template: CompetitionTemplate,
    onStart: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current

    LiquidGlassCard(
        strong = template.isOfficialCloud,
        goldBorder = template.isOfficialCloud || template.difficulty == CompetitionDifficulty.SCHOLAR
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (template.isOfficialCloud) L10n.pick(lang, "مسابقة رسمية ⭐", "Official ⭐")
                else L10n.pick(lang, template.category.badgeAr, template.category.titleEn),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = GoldPrimary
            )
            Text(
                text = L10n.pick(lang, template.difficulty.titleAr, template.difficulty.titleEn),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = EmeraldPrimary
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = L10n.pick(lang, template.titleAr, template.titleEn),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
        if (template.subtitleAr.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = L10n.pick(lang, template.subtitleAr, template.subtitleEn),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        val resolvedRewards = remember(template.id, template.winnersCount, template.rankRewards, template.prizeAr) {
            GrandCompetitionEngine.resolveRankRewards(
                winnersCount = template.winnersCount,
                customRewards = template.rankRewards,
                fallbackPrize = template.prizeAr
            )
        }
        if (resolvedRewards.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(GoldPrimary.copy(alpha = 0.10f))
                    .border(1.dp, GoldPrimary.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = L10n.pick(lang, "🏆 جوائز الفائزين (${template.winnersCount} رتب):", "🏆 Winner Rewards (${template.winnersCount} ranks):"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = GoldPrimary
                )
                resolvedRewards.take(3).forEachIndexed { idx, reward ->
                    Text(
                        text = "${GrandCompetitionEngine.formatRankLabelAr(idx + 1)}: $reward",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (resolvedRewards.size > 3) {
                    Text(
                        text = L10n.pick(lang, "+ ${resolvedRewards.size - 3} رتب أخرى (تظهر كاملة عند التسجيل)", "+ ${resolvedRewards.size - 3} more ranks shown at registration"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item { RuleTag(L10n.pick(lang, "${template.questionCount} سؤال", "${template.questionCount} Qs"), EmeraldPrimary) }
            item { RuleTag(L10n.pick(lang, "النجاح ${template.passThresholdPercent}٪", "Pass ${template.passThresholdPercent}%"), SemanticSuccess) }
            item { RuleTag(L10n.pick(lang, "🏅 ${template.winnersCount} فائزين", "🏅 ${template.winnersCount} Winners"), GoldPrimary) }
            item { RuleTag("${template.secondsPerQuestion}s", GoldPrimary) }
            item { RuleTag("❤ ${template.maxHearts}", SemanticError) }
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("start_comp_${template.id}"),
            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(L10n.pick(lang, "التسجيل ودخول المسابقة 🏆", "Register & Enter Competition 🏆"), fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun RuleTag(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(text, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun CompetitionLeaderboardTab(entries: List<CompetitionEntryDoc>) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("competition_leaderboard_tab"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (entries.isEmpty()) {
            item {
                LiquidGlassCard(goldBorder = true) {
                    Text(
                        text = L10n.pick(
                            lang,
                            "لوحة الشرف بانتظار أوائل الناجحين! شارك في أي مسابقة وحقق نسبة النجاح ليُرفع اسمك في الصدارة.",
                            "The Honor Roll awaits its first champions! Pass any competition while signed in to claim the #1 spot."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            itemsIndexed(entries, key = { _, e -> e.id }) { idx, entry ->
                val isWinner = entry.adminAwardStatus == "WINNER"
                val medalColor = when (idx) {
                    0 -> GoldPrimary
                    1 -> Color(0xFFC0C9D6)
                    2 -> Color(0xFFCD7F32)
                    else -> EmeraldPrimary
                }
                LiquidGlassCard(strong = idx < 3 || isWinner, goldBorder = idx == 0 || isWinner) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(medalColor.copy(alpha = 0.22f))
                                .border(1.dp, medalColor, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("#${idx + 1}", fontWeight = FontWeight.Black, color = medalColor)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = entry.contestantName.ifBlank { "متسابق نور" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                if (isWinner) {
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (entry.awardRank > 0) "👑 ${GrandCompetitionEngine.formatRankLabelAr(entry.awardRank)}" else "👑",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldPrimary
                                    )
                                }
                            }
                            Text(
                                text = listOf(entry.competitionTitleAr, entry.city).filter { it.isNotBlank() }.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (isWinner && entry.awardRewardText.isNotBlank()) {
                                Text(
                                    text = "🎁 ${entry.awardRewardText}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldPrimary
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${entry.scorePercent}%",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = SemanticSuccess
                            )
                            Text(
                                text = "${entry.pointsEarned} " + L10n.pick(lang, "نقطة", "pts"),
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MyCompetitionResultsTab(entries: List<CompetitionEntryDoc>, isSignedIn: Boolean) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("my_competition_results_tab"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!isSignedIn) {
            item {
                LiquidGlassCard(goldBorder = true) {
                    Text(
                        text = L10n.pick(
                            lang,
                            "يرجى تسجيل الدخول بحساب Google من صفحة الإعدادات لحفظ شهاداتك ونتائجك وملاحظات إدارة المسابقات سحابياً.",
                            "Please sign in with Google in Settings to sync your competition certificates and Admin award notices."
                        ),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else if (entries.isEmpty()) {
            item {
                LiquidGlassCard {
                    Text(
                        text = L10n.pick(
                            lang,
                            "لم تشارك في أي مسابقة كبرى بعد. اختر مسابقة من التبويب الأول وابدأ التحدي الآن!",
                            "You have not completed any Grand Competition yet. Choose one from the first tab to start!"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(entries, key = { it.id }) { entry ->
                val passed = entry.resultStatus == "PASSED"
                val award = AdminAwardStatus.fromKey(entry.adminAwardStatus)
                LiquidGlassCard(goldBorder = award == AdminAwardStatus.WINNER || passed) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = entry.competitionTitleAr,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        RuleTag(
                            text = if (passed) L10n.pick(lang, "ناجح ✅", "PASSED ✅") else L10n.pick(lang, "راسب ❌", "FAILED ❌"),
                            color = if (passed) SemanticSuccess else SemanticError
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${entry.scorePercent}% (${entry.correctCount}/${entry.totalQuestions}) · ${entry.gradeLabelAr} · ${entry.pointsEarned} " + L10n.pick(lang, "نقطة", "pts"),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (passed) GoldPrimary else SemanticError
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (award == AdminAwardStatus.WINNER) Icons.Rounded.WorkspacePremium else Icons.Rounded.MilitaryTech,
                            contentDescription = null,
                            tint = if (award == AdminAwardStatus.WINNER) GoldPrimary else EmeraldPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (award == AdminAwardStatus.WINNER && entry.awardRank > 0) {
                                "👑 ${GrandCompetitionEngine.formatRankLabelAr(entry.awardRank)}"
                            } else {
                                L10n.pick(lang, award.labelAr, award.labelEn)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (award == AdminAwardStatus.WINNER) GoldPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (award == AdminAwardStatus.WINNER && entry.awardRewardText.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "🎁 " + L10n.pick(lang, "مكافأتك المعتمدة: ${entry.awardRewardText}", "Your Reward: ${entry.awardRewardText}"),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = GoldPrimary
                        )
                    }
                    if (entry.adminNote.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "💬 " + L10n.pick(lang, "رسالة إدارة نور: ${entry.adminNote}", "NOOR Admin Note: ${entry.adminNote}"),
                            style = MaterialTheme.typography.bodySmall,
                            color = GoldPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflinePracticeQuizTab(
    viewModel: EcosystemViewModel,
    initialCategory: String
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current

    val allQuestions by viewModel.quizQuestions.collectAsStateWithLifecycle()
    val attempts by viewModel.quizAttempts.collectAsStateWithLifecycle()

    var selectedCategory by remember { mutableStateOf(initialCategory) }
    var selectedDifficulty by remember { mutableStateOf("ALL") }

    var activeQuiz by remember { mutableStateOf<List<CustomQuizQuestionEntity>>(emptyList()) }
    var currentIdx by remember { mutableIntStateOf(0) }
    var selectedAnswerIdx by remember { mutableStateOf<Int?>(null) }
    var score by remember { mutableIntStateOf(0) }
    var quizFinished by remember { mutableStateOf(false) }

    val categories = listOf(
        "ALL" to L10n.pick(lang, "الكل", "All"),
        "QURAN" to L10n.pick(lang, "القرآن", "Quran"),
        "HADITH" to L10n.pick(lang, "الحديث", "Hadith"),
        "TAJWEED" to L10n.pick(lang, "التجويد", "Tajweed"),
        "KNOWLEDGE" to L10n.pick(lang, "ثقافة إسلامية", "Knowledge"),
        "MEMORIZATION" to L10n.pick(lang, "الحفظ", "Memorization"),
        "KIDS" to L10n.pick(lang, "الأشبال", "Kids")
    )

    val difficulties = listOf(
        "ALL" to L10n.pick(lang, "جميع المستويات", "All Levels"),
        "EASY" to L10n.pick(lang, "سهل", "Easy"),
        "MEDIUM" to L10n.pick(lang, "متوسط", "Medium"),
        "HARD" to L10n.pick(lang, "متقدم", "Hard")
    )

    val matchingPool = remember(allQuestions, selectedCategory, selectedDifficulty) {
        allQuestions.filter { q ->
            val catOk = selectedCategory == "ALL" || q.category.equals(selectedCategory, ignoreCase = true)
            val diffOk = selectedDifficulty == "ALL" || q.difficulty.equals(selectedDifficulty, ignoreCase = true)
            catOk && diffOk
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (activeQuiz.isEmpty()) {
            item {
                LiquidGlassCard(strong = true, goldBorder = true) {
                    Text(L10n.pick(lang, "تدريب محلي بدون إنترنت:", "Offline Practice Mode:"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = GoldPrimary)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(categories) { (k, label) ->
                            LiquidGlassChip(label, selectedCategory == k, { selectedCategory = k })
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(difficulties) { (k, label) ->
                            LiquidGlassChip(label, selectedDifficulty == k, { selectedDifficulty = k })
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val list = matchingPool.shuffled().take(10).map { q ->
                                val origOpts = listOf(q.optionA, q.optionB, q.optionC, q.optionD)
                                val safeCorrect = q.correctIndex.coerceIn(0, 3)
                                val perm = listOf(0, 1, 2, 3).shuffled()
                                val newCorrect = perm.indexOf(safeCorrect).coerceIn(0, 3)
                                q.copy(
                                    optionA = origOpts[perm[0]],
                                    optionB = origOpts[perm[1]],
                                    optionC = origOpts[perm[2]],
                                    optionD = origOpts[perm[3]],
                                    correctIndex = newCorrect
                                )
                            }
                            if (list.isNotEmpty()) {
                                activeQuiz = list
                                currentIdx = 0
                                selectedAnswerIdx = null
                                score = 0
                                quizFinished = false
                            }
                        },
                        enabled = matchingPool.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("start_quiz_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep)
                    ) {
                        Text(
                            L10n.pick(lang, "بدء التدريب (${matchingPool.size} سؤال متاح)", "Start Practice (${matchingPool.size} available)"),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (attempts.isNotEmpty()) {
                item {
                    NoorSectionHeader(L10n.pick(lang, "سجل المحاولات المحلية (${attempts.size})", "Local History (${attempts.size})"))
                }
                items(attempts.take(10), key = { it.id }) { a ->
                    val pct = if (a.totalQuestions > 0) (a.score * 100) / a.totalQuestions else 0
                    LiquidGlassCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${a.category} · ${a.difficulty}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${a.score}/${a.totalQuestions} ($pct%)",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (pct >= 75) SemanticSuccess else GoldPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        } else if (quizFinished) {
            val pct = if (activeQuiz.isNotEmpty()) (score * 100) / activeQuiz.size else 0
            item {
                LiquidGlassCard(strong = true, goldBorder = true) {
                    Text(L10n.pick(lang, "نتيجة التدريب", "Practice Result"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = GoldPrimary)
                    Spacer(Modifier.height(8.dp))
                    Text("$score / ${activeQuiz.size} ($pct%)", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.ExtraBold, color = if (pct >= 75) SemanticSuccess else GoldPrimary)
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { activeQuiz = emptyList() },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep)
                    ) {
                        Text(L10n.pick(lang, "العودة لاختيار التدريب", "Back to Practice"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            val q = activeQuiz[currentIdx]
            val opts = listOf(q.optionA, q.optionB, q.optionC, q.optionD)
            item {
                LiquidGlassCard(strong = true, goldBorder = true) {
                    Text(
                        L10n.pick(lang, "السؤال ${currentIdx + 1} من ${activeQuiz.size}", "Question ${currentIdx + 1} of ${activeQuiz.size}"),
                        style = MaterialTheme.typography.labelLarge,
                        color = GoldPrimary
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(q.questionAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    opts.forEachIndexed { idx, optText ->
                        val answered = selectedAnswerIdx != null
                        val isCorrect = idx == q.correctIndex
                        val isChosen = idx == selectedAnswerIdx
                        val containerColor = when {
                            !answered -> MaterialTheme.colorScheme.surfaceVariant
                            isCorrect -> SemanticSuccess.copy(alpha = 0.25f)
                            isChosen -> SemanticError.copy(alpha = 0.25f)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        OutlinedButton(
                            onClick = {
                                if (!answered) {
                                    selectedAnswerIdx = idx
                                    if (isCorrect) score++
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = containerColor)
                        ) {
                            Text(optText, fontWeight = if (isChosen || (answered && isCorrect)) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                    if (selectedAnswerIdx != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(q.explanationAr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                if (currentIdx + 1 < activeQuiz.size) {
                                    currentIdx++
                                    selectedAnswerIdx = null
                                } else {
                                    quizFinished = true
                                    viewModel.saveQuizAttempt(selectedCategory, selectedDifficulty, score, activeQuiz.size)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep)
                        ) {
                            Text(
                                if (currentIdx + 1 < activeQuiz.size) L10n.pick(lang, "السؤال التالي", "Next Question")
                                else L10n.pick(lang, "إنهاء وعرض النتيجة", "Finish"),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
