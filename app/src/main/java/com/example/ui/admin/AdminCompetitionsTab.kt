package com.example.ui.admin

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.cloud.CompetitionDoc
import com.example.data.cloud.CompetitionEntryDoc
import com.example.domain.competition.AdminAwardStatus
import com.example.domain.competition.CompetitionCategory
import com.example.domain.competition.CompetitionDifficulty
import com.example.domain.competition.GrandCompetitionEngine
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.viewmodel.AdminViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Super Admin Grand Competitions & Contestants Command Center.
 * Displays real-time applicants with Pass/Fail status, exact grades, crown winner / approve / note / disqualify actions,
 * plus an Official Competition Creator to publish custom live competitions into Firestore.
 */
@Composable
fun AdminCompetitionsTab(
    adminViewModel: AdminViewModel,
    onRequireMfa: (() -> Unit) -> Unit
) {
    val lang = LocalAppLanguage.current
    val entries by adminViewModel.allCompetitionEntries.collectAsStateWithLifecycle()
    val competitions by adminViewModel.allCompetitions.collectAsStateWithLifecycle()

    var subTab by remember { mutableIntStateOf(0) } // 0 = Applicants, 1 = Official Competitions
    var searchQuery by remember { mutableStateOf("") }
    var filterKey by remember { mutableStateOf("ALL") } // ALL, PASSED, FAILED, WINNER, PENDING

    var reviewingEntry by remember { mutableStateOf<CompetitionEntryDoc?>(null) }
    var editingCompetition by remember { mutableStateOf<CompetitionDoc?>(null) }
    var showCreateCompetitionDialog by remember { mutableStateOf(false) }

    val passedCount = remember(entries) { entries.count { it.resultStatus == "PASSED" } }
    val failedCount = remember(entries) { entries.count { it.resultStatus != "PASSED" } }
    val winnersCount = remember(entries) { entries.count { it.adminAwardStatus == "WINNER" } }
    val passRate = remember(entries, passedCount) {
        if (entries.isEmpty()) 0 else ((passedCount * 100) / entries.size)
    }

    val filteredEntries = remember(entries, searchQuery, filterKey) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        entries.filter { e ->
            val filterOk = when (filterKey) {
                "PASSED" -> e.resultStatus == "PASSED"
                "FAILED" -> e.resultStatus != "PASSED"
                "WINNER" -> e.adminAwardStatus == "WINNER"
                "PENDING" -> e.adminAwardStatus == "PENDING"
                else -> true
            }
            val searchOk = q.isEmpty() ||
                e.contestantName.lowercase(Locale.ROOT).contains(q) ||
                e.phoneNumber.lowercase(Locale.ROOT).contains(q) ||
                e.contestantEmail.lowercase(Locale.ROOT).contains(q) ||
                e.city.lowercase(Locale.ROOT).contains(q) ||
                e.competitionTitleAr.lowercase(Locale.ROOT).contains(q)
            filterOk && searchOk
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_competitions_tab"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionHeader(
                title = L10n.pick(lang, "مسابقات نور والمتقدمون 🏆", "Competitions & Applicants 🏆"),
                subtitle = L10n.pick(
                    lang,
                    "متابعة فورية للناجحين والراسبين وتتويج الفائزين وإدارة المسابقات الرسمية",
                    "Live Pass/Fail applicant tracker, winner awards & official competition manager"
                )
            )
        }

        // KPI Summary Grid (2x2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminKpiTile(
                        label = L10n.pick(lang, "إجمالي المتقدمين", "Total Applicants"),
                        value = entries.size.toString(),
                        icon = Icons.Rounded.People,
                        accent = AdminPalette.AccentCyan,
                        modifier = Modifier.weight(1f),
                        sublabel = L10n.pick(lang, "مشاركة مسجّلة", "recorded entries")
                    )
                    AdminKpiTile(
                        label = L10n.pick(lang, "الناجحون ✅", "Passed ✅"),
                        value = passedCount.toString(),
                        icon = Icons.Rounded.CheckCircle,
                        accent = AdminPalette.AccentEmerald,
                        modifier = Modifier.weight(1f),
                        sublabel = L10n.pick(lang, "نسبة النجاح $passRate٪", "Pass rate $passRate%")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminKpiTile(
                        label = L10n.pick(lang, "الراسبون ❌", "Failed ❌"),
                        value = failedCount.toString(),
                        icon = Icons.Rounded.Cancel,
                        accent = AdminPalette.AccentRose,
                        modifier = Modifier.weight(1f),
                        sublabel = L10n.pick(lang, "دون شرط النجاح", "below threshold")
                    )
                    AdminKpiTile(
                        label = L10n.pick(lang, "الفائزون المتوّجون 👑", "Crowned Winners 👑"),
                        value = winnersCount.toString(),
                        icon = Icons.Rounded.EmojiEvents,
                        accent = AdminPalette.GoldLuxe,
                        modifier = Modifier.weight(1f),
                        sublabel = L10n.pick(lang, "${competitions.size} مسابقة رسمية", "${competitions.size} official contests")
                    )
                }
            }
        }

        // Sub-tab Switcher
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdminFilterPill(
                    label = L10n.pick(lang, "المتقدمون والنتائج (${entries.size})", "Applicants (${entries.size})"),
                    selected = subTab == 0,
                    onClick = { subTab = 0 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_comp_subtab_applicants")
                )
                AdminFilterPill(
                    label = L10n.pick(lang, "المسابقات الرسمية (${competitions.size})", "Competitions (${competitions.size})"),
                    selected = subTab == 1,
                    onClick = { subTab = 1 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_comp_subtab_manage")
                )
            }
        }

        if (subTab == 0) {
            // Search & Filters
            item {
                AdminPanelCard(contentPadding = PaddingValues(12.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = AdminPalette.AccentCyan)
                        },
                        placeholder = {
                            Text(
                                L10n.pick(lang, "ابحث بالاسم، رقم الهاتف، الإيميل، المدينة، أو المسابقة...", "Search by name, phone, email, city, or contest..."),
                                color = AdminPalette.TextMuted,
                                fontSize = 13.sp
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_comp_search_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val filters = listOf(
                            "ALL" to L10n.pick(lang, "الكل (${entries.size})", "All (${entries.size})"),
                            "PASSED" to L10n.pick(lang, "الناجحون ✅ ($passedCount)", "Passed ($passedCount)"),
                            "FAILED" to L10n.pick(lang, "الراسبون ❌ ($failedCount)", "Failed ($failedCount)"),
                            "WINNER" to L10n.pick(lang, "الفائزون 👑 ($winnersCount)", "Winners ($winnersCount)"),
                            "PENDING" to L10n.pick(lang, "بانتظار الاعتماد", "Pending")
                        )
                        items(filters) { (key, label) ->
                            AdminFilterPill(
                                label = label,
                                selected = filterKey == key,
                                onClick = { filterKey = key }
                            )
                        }
                    }
                }
            }

            if (filteredEntries.isEmpty()) {
                item {
                    AdminPanelCard {
                        Text(
                            text = L10n.pick(
                                lang,
                                "لا يوجد متقدمون مطابقون حالياً. فور إنهاء أي مستخدم لمسابقة، ستظهر نتيجته (ناجح / راسب) هنا مباشرةً.",
                                "No matching applicants yet. As soon as users complete any competition, their Pass/Fail result appears here live."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = AdminPalette.TextSecondary
                        )
                    }
                }
            } else {
                items(filteredEntries, key = { it.id }) { entry ->
                    AdminApplicantCard(
                        entry = entry,
                        onCrownWinner = {
                            // Open Review/Crown dialog pre-set to WINNER so Super Admin picks exact rank & reward
                            reviewingEntry = entry.copy(
                                adminAwardStatus = "WINNER",
                                awardRank = if (entry.awardRank > 0) entry.awardRank else 1
                            )
                        },
                        onApprove = {
                            adminViewModel.reviewCompetitionEntry(
                                entryId = entry.id,
                                awardStatus = "APPROVED",
                                adminNote = entry.adminNote.ifBlank { "تم اعتماد النتيجة رسمياً من إدارة نور ✓" }
                            )
                        },
                        onOpenReviewDialog = { reviewingEntry = entry },
                        onDelete = {
                            onRequireMfa { adminViewModel.deleteCompetitionEntry(entry.id) }
                        }
                    )
                }
            }
        } else {
            // Official Competitions Management Sub-tab
            item {
                Button(
                    onClick = { showCreateCompetitionDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("admin_create_competition_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AdminPalette.GoldLuxe,
                        contentColor = Color(0xFF171204)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = L10n.pick(lang, "إنشاء ونشر مسابقة رسمية جديدة 🏆", "Create Official Competition 🏆"),
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            if (competitions.isEmpty()) {
                item {
                    AdminPanelCard {
                        Text(
                            text = L10n.pick(
                                lang,
                                "لم تنشر الإدارة مسابقات مخصصة بعد (البطولات الخمس المدمجة تعمل تلقائياً). اضغط الزر أعلاه لإطلاق مسابقة رسمية باسم وجائزة وشرط نجاح مخصص!",
                                "No custom official competitions published yet (the 5 built-in championships are active). Tap above to launch an official contest."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = AdminPalette.TextSecondary
                        )
                    }
                }
            } else {
                items(competitions, key = { it.id }) { comp ->
                    AdminCompetitionManageCard(
                        comp = comp,
                        applicantsCount = entries.count { it.competitionId == comp.id },
                        onToggleActive = { active -> adminViewModel.toggleOfficialCompetitionActive(comp, active) },
                        onEdit = { editingCompetition = comp },
                        onDelete = {
                            onRequireMfa { adminViewModel.deleteOfficialCompetition(comp.id) }
                        }
                    )
                }
            }
        }
    }

    // Review / Crown Winner Rank / Reward / Disqualify Dialog
    reviewingEntry?.let { target ->
        val matchedComp = remember(target.competitionId, competitions) {
            competitions.firstOrNull { it.id == target.competitionId }
        }
        val maxRanks = (matchedComp?.winnersCount ?: 3).coerceIn(1, 20)
        val compRewards = remember(matchedComp) {
            GrandCompetitionEngine.resolveRankRewards(
                winnersCount = maxRanks,
                customRewards = matchedComp?.rankRewards.orEmpty(),
                fallbackPrize = matchedComp?.prizeAr.orEmpty()
            )
        }
        var statusChoice by remember(target.id, target.adminAwardStatus) { mutableStateOf(target.adminAwardStatus) }
        var selectedRank by remember(target.id, target.awardRank) {
            mutableIntStateOf((if (target.awardRank > 0) target.awardRank else 1).coerceIn(1, maxRanks))
        }
        var rewardText by remember(target.id, target.awardRewardText) {
            mutableStateOf(
                target.awardRewardText.ifBlank {
                    compRewards.getOrNull(selectedRank - 1).orEmpty()
                }
            )
        }
        var noteText by remember(target.id) { mutableStateOf(target.adminNote) }
        AlertDialog(
            onDismissRequest = { reviewingEntry = null },
            title = { Text(L10n.pick(lang, "مراجعة وتتويج المتسابق 👑", "Review & Crown Contestant 👑")) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "${target.contestantName} · ${target.scorePercent}% (${target.correctCount}/${target.totalQuestions})",
                        fontWeight = FontWeight.Bold,
                        color = AdminPalette.GoldLuxe
                    )
                    if (target.phoneNumber.isNotBlank() || target.contestantEmail.isNotBlank()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.05f))
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (target.phoneNumber.isNotBlank()) {
                                Text("📞 ${target.phoneNumber}", style = MaterialTheme.typography.labelMedium, color = AdminPalette.AccentCyan)
                            }
                            if (target.contestantEmail.isNotBlank()) {
                                Text("✉️ ${target.contestantEmail}", style = MaterialTheme.typography.labelMedium, color = AdminPalette.TextSecondary)
                            }
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AdminAwardStatus.entries) { st ->
                            AdminFilterPill(
                                label = L10n.pick(lang, st.labelAr, st.labelEn),
                                selected = statusChoice == st.key,
                                onClick = {
                                    statusChoice = st.key
                                    if (st == AdminAwardStatus.WINNER && rewardText.isBlank()) {
                                        rewardText = compRewards.getOrNull(selectedRank - 1).orEmpty()
                                    }
                                }
                            )
                        }
                    }
                    if (statusChoice == AdminAwardStatus.WINNER.key) {
                        Text(
                            text = L10n.pick(lang, "اختر رتبة الفائز (من ١ إلى $maxRanks):", "Select Winner Rank (1..$maxRanks):"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = AdminPalette.GoldLuxe
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items((1..maxRanks).toList()) { rank ->
                                AdminFilterPill(
                                    label = GrandCompetitionEngine.formatRankLabelAr(rank),
                                    selected = selectedRank == rank,
                                    onClick = {
                                        selectedRank = rank
                                        rewardText = compRewards.getOrNull(rank - 1).orEmpty()
                                    }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = rewardText,
                            onValueChange = { rewardText = it.take(300) },
                            label = { Text(L10n.pick(lang, "مكافأة / جائزة هذا المركز 🎁", "Reward for this rank 🎁")) },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 2
                        )
                    }
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text(L10n.pick(lang, "ملاحظة المشرف (تظهر للمتسابق)", "Admin Note (visible to contestant)")) },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    adminViewModel.reviewCompetitionEntry(
                        entryId = target.id,
                        awardStatus = statusChoice,
                        adminNote = noteText,
                        awardRank = if (statusChoice == AdminAwardStatus.WINNER.key) selectedRank else 0,
                        awardRewardText = if (statusChoice == AdminAwardStatus.WINNER.key) rewardText else ""
                    )
                    reviewingEntry = null
                }) {
                    Text(L10n.pick(lang, "حفظ الاعتماد", "Save Review"))
                }
            },
            dismissButton = {
                TextButton(onClick = { reviewingEntry = null }) {
                    Text(L10n.pick(lang, "إلغاء", "Cancel"))
                }
            }
        )
    }

    // Create / Edit Official Competition Dialog
    if (showCreateCompetitionDialog || editingCompetition != null) {
        OfficialCompetitionEditorDialog(
            existing = editingCompetition,
            onDismiss = {
                showCreateCompetitionDialog = false
                editingCompetition = null
            },
            onSave = { doc ->
                adminViewModel.saveOfficialCompetition(doc)
                showCreateCompetitionDialog = false
                editingCompetition = null
            }
        )
    }
}

@Composable
private fun AdminApplicantCard(
    entry: CompetitionEntryDoc,
    onCrownWinner: () -> Unit,
    onApprove: () -> Unit,
    onOpenReviewDialog: () -> Unit,
    onDelete: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val passed = entry.resultStatus == "PASSED"
    val awardStatus = AdminAwardStatus.fromKey(entry.adminAwardStatus)
    val accent = when {
        awardStatus == AdminAwardStatus.WINNER -> AdminPalette.GoldLuxe
        awardStatus == AdminAwardStatus.DISQUALIFIED -> AdminPalette.AccentRose
        passed -> AdminPalette.AccentEmerald
        else -> AdminPalette.AccentRose
    }
    val submittedTime = remember(entry.submittedAt) {
        entry.submittedAt?.toDate()?.let {
            SimpleDateFormat("yyyy/MM/dd · HH:mm", Locale.getDefault()).format(it)
        } ?: ""
    }

    AdminPanelCard(accentBorder = accent.copy(alpha = 0.65f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.contestantName.ifBlank { "متسابق نور" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = AdminPalette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.city.ifBlank { L10n.pick(lang, "متسابق مسجّل", "Registered Contestant") },
                    style = MaterialTheme.typography.labelSmall,
                    color = AdminPalette.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            AdminStatusBadge(
                label = if (passed) L10n.pick(lang, "ناجح ✅", "PASSED ✅") else L10n.pick(lang, "راسب ❌", "FAILED ❌"),
                color = if (passed) AdminPalette.AccentEmerald else AdminPalette.AccentRose
            )
        }

        // Contestant Contact Strip (Phone + Email) for Winner Communication
        if (entry.phoneNumber.isNotBlank() || entry.contestantEmail.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(AdminPalette.AccentCyan.copy(alpha = 0.08f))
                    .border(1.dp, AdminPalette.AccentCyan.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (entry.phoneNumber.isNotBlank()) {
                    Text(
                        text = "📞 " + L10n.pick(lang, "الهاتف: ${entry.phoneNumber}", "Phone: ${entry.phoneNumber}"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = AdminPalette.AccentCyan
                    )
                }
                if (entry.contestantEmail.isNotBlank()) {
                    Text(
                        text = "✉️ " + L10n.pick(lang, "الإيميل: ${entry.contestantEmail}", "Email: ${entry.contestantEmail}"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextPrimary
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = entry.competitionTitleAr,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = AdminPalette.AccentCyan
        )

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${entry.scorePercent}% (${entry.correctCount}/${entry.totalQuestions})",
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                fontSize = 15.sp
            )
            Text(
                text = L10n.pick(lang, "شرط النجاح ${entry.passThreshold}٪ · ${entry.durationSeconds}ث", "Pass ${entry.passThreshold}% · ${entry.durationSeconds}s"),
                style = MaterialTheme.typography.labelSmall,
                color = AdminPalette.TextSecondary
            )
            Text(
                text = "${entry.pointsEarned} " + L10n.pick(lang, "نقطة", "pts"),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = AdminPalette.GoldLuxe
            )
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AdminStatusBadge(
                label = if (awardStatus == AdminAwardStatus.WINNER && entry.awardRank > 0) {
                    "👑 ${GrandCompetitionEngine.formatRankLabelAr(entry.awardRank)}"
                } else {
                    L10n.pick(lang, awardStatus.labelAr, awardStatus.labelEn)
                },
                color = when (awardStatus) {
                    AdminAwardStatus.WINNER -> AdminPalette.GoldLuxe
                    AdminAwardStatus.APPROVED -> AdminPalette.AccentEmerald
                    AdminAwardStatus.DISQUALIFIED -> AdminPalette.AccentRose
                    AdminAwardStatus.PENDING -> AdminPalette.AccentAmber
                }
            )
            if (submittedTime.isNotBlank()) {
                Text(submittedTime, style = MaterialTheme.typography.labelSmall, color = AdminPalette.TextMuted)
            }
        }

        if (awardStatus == AdminAwardStatus.WINNER && entry.awardRewardText.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "🎁 " + L10n.pick(lang, "المكافأة المعتمدة: ${entry.awardRewardText}", "Awarded Reward: ${entry.awardRewardText}"),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = AdminPalette.GoldLuxe
            )
        }

        if (entry.adminNote.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = L10n.pick(lang, "ملاحظة المشرف: ${entry.adminNote}", "Admin Note: ${entry.adminNote}"),
                style = MaterialTheme.typography.bodySmall,
                color = AdminPalette.GoldLuxe
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (passed && awardStatus != AdminAwardStatus.WINNER) {
                Button(
                    onClick = onCrownWinner,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AdminPalette.GoldLuxe,
                        contentColor = Color(0xFF171204)
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(L10n.pick(lang, "تتويج فائز", "Crown"), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
            if (passed && awardStatus == AdminAwardStatus.PENDING) {
                OutlinedButton(
                    onClick = onApprove,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(16.dp), tint = AdminPalette.AccentEmerald)
                    Spacer(Modifier.width(4.dp))
                    Text(L10n.pick(lang, "اعتماد", "Approve"), fontSize = 12.sp, color = AdminPalette.AccentEmerald, maxLines = 1)
                }
            }
            OutlinedButton(
                onClick = onOpenReviewDialog,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = "Review Note", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(L10n.pick(lang, "مراجعة", "Review"), fontSize = 12.sp, maxLines = 1)
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.Delete, contentDescription = "Delete Entry", tint = AdminPalette.AccentRose)
            }
        }
    }
}

@Composable
private fun AdminCompetitionManageCard(
    comp: CompetitionDoc,
    applicantsCount: Int,
    onToggleActive: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val cat = CompetitionCategory.fromKey(comp.category)
    val diff = CompetitionDifficulty.fromKey(comp.difficulty)
    AdminPanelCard(accentBorder = if (comp.active) AdminPalette.GoldLuxe else AdminPalette.TextMuted) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = comp.titleAr,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = AdminPalette.TextPrimary
                )
                if (comp.prizeAr.isNotBlank()) {
                    Text(
                        text = "🏆 ${comp.prizeAr}",
                        style = MaterialTheme.typography.labelMedium,
                        color = AdminPalette.GoldLuxe
                    )
                }
            }
            Switch(checked = comp.active, onCheckedChange = onToggleActive)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "${cat.titleAr} · ${diff.titleAr} · ${comp.questionCount} سؤال · شرط النجاح ${comp.passThreshold}٪ · 🏅 ${comp.winnersCount} رتب فائزين",
            style = MaterialTheme.typography.labelSmall,
            color = AdminPalette.TextSecondary
        )
        val previewRewards = remember(comp.id, comp.winnersCount, comp.rankRewards, comp.prizeAr) {
            GrandCompetitionEngine.resolveRankRewards(comp.winnersCount, comp.rankRewards, comp.prizeAr)
        }
        if (previewRewards.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                previewRewards.take(4).forEachIndexed { idx, r ->
                    Text(
                        text = "${GrandCompetitionEngine.formatRankLabelAr(idx + 1)}: $r",
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.GoldLuxe,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (previewRewards.size > 4) {
                    Text(
                        text = "+ ${previewRewards.size - 4} رتب إضافية",
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextMuted
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AdminStatusBadge(
                label = L10n.pick(lang, "$applicantsCount متقدم", "$applicantsCount applicants"),
                color = AdminPalette.AccentCyan
            )
            Row {
                IconButton(onClick = onEdit, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit Competition", tint = AdminPalette.AccentCyan)
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete Competition", tint = AdminPalette.AccentRose)
                }
            }
        }
    }
}

@Composable
private fun OfficialCompetitionEditorDialog(
    existing: CompetitionDoc?,
    onDismiss: () -> Unit,
    onSave: (CompetitionDoc) -> Unit
) {
    val lang = LocalAppLanguage.current
    var titleAr by remember { mutableStateOf(existing?.titleAr ?: "مسابقة نور الكبرى") }
    var subtitleAr by remember { mutableStateOf(existing?.subtitleAr ?: "اختبار علمي قوي جداً مع نظام نجاح ورسوب صارم ومكافآت للفائزين") }
    var prizeAr by remember { mutableStateOf(existing?.prizeAr ?: "وسام التميز + جوائز نقدية وشهادات معتمدة") }
    var winnersCount by remember { mutableIntStateOf((existing?.winnersCount ?: 3).coerceIn(1, 20)) }
    var rankRewardsList by remember {
        val initial = GrandCompetitionEngine.resolveRankRewards(
            winnersCount = (existing?.winnersCount ?: 3).coerceIn(1, 20),
            customRewards = existing?.rankRewards.orEmpty(),
            fallbackPrize = existing?.prizeAr.orEmpty()
        )
        mutableStateOf(initial)
    }
    var category by remember { mutableStateOf(existing?.category ?: CompetitionCategory.MIXED_SCHOLARS.key) }
    var difficulty by remember { mutableStateOf(existing?.difficulty ?: CompetitionDifficulty.SCHOLAR.key) }
    var questionCount by remember { mutableStateOf((existing?.questionCount ?: 12).toString()) }
    var passThreshold by remember { mutableStateOf((existing?.passThreshold ?: 80).toString()) }
    var secondsPerQ by remember { mutableStateOf((existing?.secondsPerQuestion ?: 20).toString()) }
    var maxHearts by remember { mutableStateOf((existing?.maxHearts ?: 3).toString()) }
    var active by remember { mutableStateOf(existing?.active ?: true) }

    fun updateWinnersCount(nextCount: Int) {
        val clamped = nextCount.coerceIn(1, 20)
        winnersCount = clamped
        rankRewardsList = (0 until clamped).map { idx ->
            rankRewardsList.getOrNull(idx) ?: when (idx) {
                0 -> "جائزة المركز الأول الذهبية"
                1 -> "جائزة المركز الثاني الفضية"
                2 -> "جائزة المركز الثالث البرونزية"
                else -> "مكافأة ${GrandCompetitionEngine.formatRankLabelAr(idx + 1)}"
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (existing == null) L10n.pick(lang, "إنشاء مسابقة رسمية جديدة 🏆", "Create Official Competition 🏆")
                else L10n.pick(lang, "تعديل المسابقة الرسمية", "Edit Official Competition")
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = titleAr,
                    onValueChange = { titleAr = it },
                    label = { Text(L10n.pick(lang, "عنوان المسابقة", "Competition Title")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subtitleAr,
                    onValueChange = { subtitleAr = it },
                    label = { Text(L10n.pick(lang, "وصف المسابقة", "Description")) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = prizeAr,
                    onValueChange = { prizeAr = it },
                    label = { Text(L10n.pick(lang, "ملخص الجوائز العام", "Overall Prize Summary")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Configurable Winner Ranks Count & Per-Rank Custom Rewards
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AdminPalette.GoldLuxe.copy(alpha = 0.09f))
                        .border(1.dp, AdminPalette.GoldLuxe.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = L10n.pick(lang, "🏅 عدد رتب الفائزين:", "🏅 Winner Ranks Count:"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = AdminPalette.GoldLuxe
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { updateWinnersCount(winnersCount - 1) },
                                enabled = winnersCount > 1,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                            ) { Text("-", fontWeight = FontWeight.Black) }
                            Text(
                                text = "$winnersCount",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = AdminPalette.GoldLuxe
                            )
                            OutlinedButton(
                                onClick = { updateWinnersCount(winnersCount + 1) },
                                enabled = winnersCount < 20,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                            ) { Text("+", fontWeight = FontWeight.Black) }
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(1, 3, 5, 10)) { preset ->
                            AdminFilterPill(
                                label = L10n.pick(lang, "$preset فائزين", "$preset Ranks"),
                                selected = winnersCount == preset,
                                onClick = { updateWinnersCount(preset) }
                            )
                        }
                    }
                    rankRewardsList.forEachIndexed { idx, rewardValue ->
                        OutlinedTextField(
                            value = rewardValue,
                            onValueChange = { updated ->
                                rankRewardsList = rankRewardsList.toMutableList().apply {
                                    this[idx] = updated.take(180)
                                }
                            },
                            label = { Text(GrandCompetitionEngine.formatRankLabelAr(idx + 1)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Text(L10n.pick(lang, "المجال العلمي:", "Category:"), style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CompetitionCategory.entries) { c ->
                        AdminFilterPill(
                            label = L10n.pick(lang, c.badgeAr, c.titleEn),
                            selected = category == c.key,
                            onClick = { category = c.key }
                        )
                    }
                }
                Text(L10n.pick(lang, "مستوى القوة:", "Difficulty:"), style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CompetitionDifficulty.entries) { d ->
                        AdminFilterPill(
                            label = L10n.pick(lang, d.titleAr, d.titleEn),
                            selected = difficulty == d.key,
                            onClick = { difficulty = d.key }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = questionCount,
                        onValueChange = { questionCount = it.filter(Char::isDigit).take(2) },
                        label = { Text(L10n.pick(lang, "عدد الأسئلة", "Questions")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = passThreshold,
                        onValueChange = { passThreshold = it.filter(Char::isDigit).take(3) },
                        label = { Text(L10n.pick(lang, "نسبة النجاح %", "Pass %")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = secondsPerQ,
                        onValueChange = { secondsPerQ = it.filter(Char::isDigit).take(3) },
                        label = { Text(L10n.pick(lang, "ثواني/سؤال", "Sec/Q")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxHearts,
                        onValueChange = { maxHearts = it.filter(Char::isDigit).take(1) },
                        label = { Text(L10n.pick(lang, "عدد القلوب", "Hearts")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(L10n.pick(lang, "مفعّلة ومفتوحة للمتسابقين", "Active & Open to Contestants"))
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanRewards = rankRewardsList
                        .take(winnersCount)
                        .map { it.trim().take(180) }
                        .filter { it.isNotBlank() }
                    val doc = (existing ?: CompetitionDoc()).copy(
                        titleAr = titleAr.trim().ifBlank { "مسابقة نور الرسمية" },
                        titleEn = titleAr.trim().ifBlank { "NOOR Official Contest" },
                        subtitleAr = subtitleAr.trim(),
                        subtitleEn = subtitleAr.trim(),
                        prizeAr = prizeAr.trim().ifBlank { cleanRewards.firstOrNull().orEmpty() },
                        prizeEn = prizeAr.trim().ifBlank { cleanRewards.firstOrNull().orEmpty() },
                        winnersCount = winnersCount.coerceIn(1, 20),
                        rankRewards = cleanRewards,
                        category = category,
                        difficulty = difficulty,
                        questionCount = (questionCount.toIntOrNull() ?: 15).coerceIn(5, 40),
                        passThreshold = (passThreshold.toIntOrNull() ?: 80).coerceIn(50, 100),
                        secondsPerQuestion = (secondsPerQ.toIntOrNull() ?: 20).coerceIn(10, 90),
                        maxHearts = (maxHearts.toIntOrNull() ?: 3).coerceIn(1, 5),
                        active = active
                    )
                    onSave(doc)
                }
            ) {
                Text(L10n.pick(lang, "حفظ ونشر المسابقة", "Publish Contest"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(L10n.pick(lang, "إلغاء", "Cancel"))
            }
        }
    )
}
