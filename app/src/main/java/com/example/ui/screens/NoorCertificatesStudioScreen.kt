package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.cloud.AppVersionGate
import com.example.data.cloud.CompetitionEntryDoc
import com.example.domain.certificates.CertificateCategory
import com.example.domain.certificates.CertificateTheme
import com.example.domain.certificates.NoorCertificateRenderer
import com.example.domain.certificates.NoorCertificateSpec
import com.example.domain.competition.GrandCompetitionEngine
import com.example.domain.model.AppLanguage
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
import com.example.viewmodel.EcosystemViewModel
import com.example.viewmodel.NoorViewModel

/**
 * Role-Aware Official Certificates Vault & Super Admin Studio:
 * - REGULAR USERS: Strictly read-only vault showing ONLY official certificates crowned & issued
 *   by NOOR Super Admin (`adminAwardStatus == "WINNER"` enforced by Firestore rules). Users CANNOT
 *   self-issue, fabricate, or edit any certificate name, title, score, or rank.
 * - SUPER ADMIN (`resolvedRole.isPrivileged`): Full official certificate design & issuance studio.
 */
@Composable
fun NoorCertificatesStudioScreen(
    viewModel: NoorViewModel,
    ecosystemViewModel: EcosystemViewModel,
    onBack: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val resolvedRole by viewModel.resolvedAdminRole.collectAsStateWithLifecycle()

    if (resolvedRole.isPrivileged) {
        SuperAdminCertificateStudioContent(
            viewModel = viewModel,
            ecosystemViewModel = ecosystemViewModel,
            onBack = onBack
        )
    } else {
        UserOfficialCertificatesVault(
            viewModel = viewModel,
            ecosystemViewModel = ecosystemViewModel,
            onBack = onBack
        )
    }
}

/**
 * Strictly Locked Official Certificates Vault for Regular Users.
 * Only unlocks certificates whose Firestore document has `adminAwardStatus == "WINNER"` (written exclusively by Super Admin).
 */
@Composable
private fun UserOfficialCertificatesVault(
    viewModel: NoorViewModel,
    ecosystemViewModel: EcosystemViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val isAr = lang == AppLanguage.ARABIC
    val noorColors = LocalNoorColors.current
    val globalConfig by viewModel.globalAppConfig.collectAsStateWithLifecycle()
    val myCompetitionEntries by ecosystemViewModel.myCompetitionEntries.collectAsStateWithLifecycle()

    // STRICT: Only Super-Admin-crowned winners (`adminAwardStatus == "WINNER"`) appear here!
    val officiallyAwardedEntries = remember(myCompetitionEntries) {
        myCompetitionEntries.filter { it.adminAwardStatus == "WINNER" }
    }
    val pendingPassedCount = remember(myCompetitionEntries) {
        myCompetitionEntries.count { it.resultStatus == "PASSED" && it.adminAwardStatus != "WINNER" && it.adminAwardStatus != "DISQUALIFIED" }
    }
    val channelUrl = remember(globalConfig.updateChannelUrl) {
        AppVersionGate.resolveSafeUpdateUrl(globalConfig.updateChannelUrl)
    }

    var selectedEntryId by remember(officiallyAwardedEntries) {
        mutableStateOf(officiallyAwardedEntries.firstOrNull()?.id.orEmpty())
    }
    val selectedEntry = remember(officiallyAwardedEntries, selectedEntryId) {
        officiallyAwardedEntries.firstOrNull { it.id == selectedEntryId } ?: officiallyAwardedEntries.firstOrNull()
    }
    var selectedTheme by remember { mutableStateOf(CertificateTheme.EMERALD_ROYAL) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("user_official_certificates_vault")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "شهاداتي المعتمدة 🏆", "My Official Certificates 🏆"),
            subtitle = L10n.pick(
                lang,
                "الشهادات الرسمية الصادرة والمعتمدة حصرياً من السوبر أدمن لفائزي مسابقات نور",
                "Verified certificates issued exclusively by NOOR Super Admin for competition winners"
            ),
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (selectedEntry == null) {
                // Locked Vault Empty State — No Self-Issuance Possible!
                item {
                    LiquidGlassCard(
                        strong = true,
                        goldBorder = true,
                        modifier = Modifier.testTag("user_certificates_locked_state")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(GoldPrimary.copy(alpha = 0.16f))
                                    .border(1.5.dp, GoldPrimary, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = noorColors.goldAccent,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "لا توجد شهادات معتمدة في خزينتك بعد",
                                    "No Official Certificates Issued Yet"
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = noorColors.goldAccent,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "حفاظاً على مصداقية المسابقات، لا يمكن لأي مستخدم إصدار شهادة لنفسه. يتم اختيار الفائزين وإصدار الشهادات الرسمية حصرياً من قِبل السوبر أدمن وإرسالها لك مباشرةً هنا.",
                                    "To guarantee authenticity, certificates cannot be self-issued. Winners are selected and official certificates are issued exclusively by NOOR Super Admin and delivered directly here."
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            if (pendingPassedCount > 0) {
                                Spacer(Modifier.height(14.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(noorColors.emeraldAccent.copy(alpha = 0.14f))
                                        .border(1.dp, noorColors.emeraldAccent.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = L10n.pick(
                                            lang,
                                            "✓ لديك $pendingPassedCount نتيجة نجاح مسجّلة قيد مراجعة السوبر أدمن لاختيار الفائزين وإصدار الشهادات.",
                                            "✓ You have $pendingPassedCount passed competition result(s) currently under Super Admin review."
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = noorColors.emeraldAccent,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Officially Crowned Winner Certificate (Read-Only Locked Data!)
                val lockedSpec = buildOfficialWinnerSpec(selectedEntry, selectedTheme, channelUrl, isAr)

                item {
                    RoyalCertificatePreviewCard(spec = lockedSpec)
                }

                // Download & Share officially awarded PNG
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val bmp = NoorCertificateRenderer.renderCertificateBitmap(context, lockedSpec)
                                val caption = L10n.pick(
                                    lang,
                                    "🏆 بفضل الله تم تتويجي رسمياً من إدارة تطبيق نور (${lockedSpec.rankLabel}) في «${lockedSpec.achievementTitle}»!\nرقم الشهادة: ${lockedSpec.serialCode}\n$channelUrl",
                                    "🏆 Alhamdulillah! Officially crowned by NOOR Admin (${lockedSpec.rankLabel}) in '${lockedSpec.achievementTitle}'!\nSerial: ${lockedSpec.serialCode}\n$channelUrl"
                                )
                                NoorCertificateRenderer.shareImageBitmap(context, bmp, "noor_official_winner_cert", caption)
                                    .onFailure {
                                        Toast.makeText(context, L10n.pick(lang, "تعذّرت مشاركة الشهادة", "Share failed"), Toast.LENGTH_SHORT).show()
                                    }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("user_awarded_cert_share_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(L10n.pick(lang, "مشاركة شهادتي", "Share Certificate"), fontWeight = FontWeight.ExtraBold)
                        }
                        OutlinedButton(
                            onClick = {
                                val bmp = NoorCertificateRenderer.renderCertificateBitmap(context, lockedSpec)
                                NoorCertificateRenderer.saveImageToGallery(context, bmp, "NOOR_Official_Winner_Cert")
                                    .onSuccess {
                                        Toast.makeText(
                                            context,
                                            L10n.pick(lang, "✓ تم حفظ شهادتك الرسمية في المعرض (Pictures/NOOR)", "✓ Official certificate saved to Gallery (Pictures/NOOR)"),
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                    .onFailure {
                                        Toast.makeText(context, L10n.pick(lang, "تعذّر الحفظ في المعرض", "Could not save to gallery"), Toast.LENGTH_SHORT).show()
                                    }
                            },
                            modifier = Modifier
                                .weight(0.9f)
                                .height(50.dp)
                                .testTag("user_awarded_cert_save_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(L10n.pick(lang, "حفظ بالمعرض", "Save PNG"), fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Visual frame theme selector only (fields remain 100% locked!)
                item {
                    LiquidGlassCard {
                        Text(
                            text = L10n.pick(lang, "اختر لون الإطار الملكي (البيانات معتمدة ومقفلة من السوبر أدمن)", "Frame Theme (Official data is verified & locked by Admin)"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = noorColors.goldAccent
                        )
                        Spacer(Modifier.height(8.dp))
                        RoyalThemePickerRow(selectedTheme = selectedTheme, onSelect = { selectedTheme = it })
                    }
                }

                // List of all officially crowned certificates if user won multiple competitions
                item {
                    LiquidGlassCard(goldBorder = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = noorColors.goldAccent)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "شهادات الفوز المعتمدة من الإدارة (${officiallyAwardedEntries.size})",
                                    "Admin-Issued Winner Certificates (${officiallyAwardedEntries.size})"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = noorColors.goldAccent
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            officiallyAwardedEntries.forEach { entry ->
                                val isSelected = entry.id == selectedEntry.id
                                val rankText = if (entry.awardRank > 0) {
                                    GrandCompetitionEngine.formatRankLabelAr(entry.awardRank)
                                } else {
                                    L10n.pick(lang, "فائز معتمد 👑", "Official Winner 👑")
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isSelected) GoldPrimary.copy(alpha = 0.16f)
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                        )
                                        .border(
                                            if (isSelected) 1.5.dp else 1.dp,
                                            if (isSelected) GoldPrimary else noorColors.emeraldAccent.copy(alpha = 0.4f),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { selectedEntryId = entry.id }
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.competitionTitleAr, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "👑 $rankText · ${entry.scorePercent}%" +
                                                if (entry.awardRewardText.isNotBlank()) " · 🎁 ${entry.awardRewardText}" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = noorColors.goldAccent
                                        )
                                    }
                                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = noorColors.emeraldAccent, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Super Admin Official Certificate Issuance Studio (only accessible when `resolvedRole.isPrivileged`).
 */
@Composable
private fun SuperAdminCertificateStudioContent(
    viewModel: NoorViewModel,
    ecosystemViewModel: EcosystemViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val isAr = lang == AppLanguage.ARABIC
    val noorColors = LocalNoorColors.current
    val globalConfig by viewModel.globalAppConfig.collectAsStateWithLifecycle()
    val leaderboard by ecosystemViewModel.competitionLeaderboard.collectAsStateWithLifecycle()

    val crownedWinners = remember(leaderboard) {
        leaderboard.filter { it.adminAwardStatus == "WINNER" }
    }
    val channelUrl = remember(globalConfig.updateChannelUrl) {
        AppVersionGate.resolveSafeUpdateUrl(globalConfig.updateChannelUrl)
    }

    var selectedCategory by remember { mutableStateOf(CertificateCategory.COMPETITION_PASS) }
    var selectedTheme by remember { mutableStateOf(CertificateTheme.EMERALD_ROYAL) }
    var recipientName by remember { mutableStateOf(crownedWinners.firstOrNull()?.contestantName ?: "") }
    var achievementTitle by remember { mutableStateOf(L10n.pick(lang, selectedCategory.defaultTitleAr, selectedCategory.defaultTitleEn)) }
    var detailLine by remember { mutableStateOf(L10n.pick(lang, selectedCategory.defaultDetailAr, selectedCategory.defaultDetailEn)) }
    var scoreBadge by remember { mutableStateOf(L10n.pick(lang, "النتيجة: ٩٥٪ · ممتاز", "Score: 95% · Distinction", "Natija: 95% · A'lo", "Результат: 95% · Отлично")) }
    var rankLabel by remember { mutableStateOf(L10n.pick(lang, "المركز الأول 🥇", "1st Place 🥇", "1-o'rin 🥇", "1-е место 🥇")) }
    var serialCode by remember { mutableStateOf(NoorCertificateRenderer.generateSerialCode()) }

    val activeSpec = remember(recipientName, selectedCategory, achievementTitle, detailLine, scoreBadge, rankLabel, selectedTheme, serialCode, channelUrl, lang) {
        NoorCertificateSpec(
            recipientName = recipientName.ifBlank { L10n.pick(lang, "اسم الفائز", "Winner Name", "G'olib ismi", "Имя победителя") },
            category = selectedCategory,
            achievementTitle = achievementTitle,
            detailLine = detailLine,
            scoreBadge = scoreBadge,
            rankLabel = rankLabel,
            dateText = NoorCertificateRenderer.formatTodayDate(lang),
            serialCode = serialCode,
            channelUrl = channelUrl,
            theme = selectedTheme,
            isArabic = isAr
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("noor_certificates_studio_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "استوديو السوبر أدمن للشهادات 👑", "Super Admin Certificates Studio 👑"),
            subtitle = L10n.pick(
                lang,
                "حصري للمشرف الأعلى — تصميم وإصدار ومشاركة شهادات الفائزين المعتمدة",
                "Super Admin Exclusive — Design, issue & share official winner certificates"
            ),
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(GoldPrimary.copy(alpha = 0.14f))
                        .border(1.dp, GoldPrimary.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = noorColors.goldAccent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = L10n.pick(
                            lang,
                            "وضع السوبر أدمن مفعّل: يمكنك إصدار الشهادات لأي فائز ومشاركتها، بينما لا يستطيع المستخدم العادي إصدار أي شهادة لنفسه.",
                            "Super Admin Mode: Only you can issue & export custom certificates; regular users only see certificates you crown for them."
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = noorColors.goldAccent
                    )
                }
            }

            item {
                RoyalCertificatePreviewCard(spec = activeSpec)
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val bmp = NoorCertificateRenderer.renderCertificateBitmap(context, activeSpec)
                            val caption = L10n.pick(
                                lang,
                                "👑 تهنئة رسمية من إدارة تطبيق نور للفائز/ة «${activeSpec.recipientName}» — ${activeSpec.rankLabel} في «${activeSpec.achievementTitle}» 🏆\nالرقم المرجعي: ${activeSpec.serialCode}\nحمّل تطبيق نور: $channelUrl",
                                "👑 Official Congratulations from NOOR Admin to '${activeSpec.recipientName}' — ${activeSpec.rankLabel} in '${activeSpec.achievementTitle}' 🏆\nSerial: ${activeSpec.serialCode}\n$channelUrl"
                            )
                            NoorCertificateRenderer.shareImageBitmap(context, bmp, "noor_admin_issued_cert", caption)
                                .onFailure {
                                    Toast.makeText(context, L10n.pick(lang, "تعذّرت مشاركة الشهادة", "Share failed"), Toast.LENGTH_SHORT).show()
                                }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("cert_studio_share_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(L10n.pick(lang, "إرسال ومشاركة الشهادة", "Send & Share PNG"), fontWeight = FontWeight.ExtraBold)
                    }
                    OutlinedButton(
                        onClick = {
                            val bmp = NoorCertificateRenderer.renderCertificateBitmap(context, activeSpec)
                            NoorCertificateRenderer.saveImageToGallery(context, bmp, "NOOR_Official_Cert")
                                .onSuccess {
                                    Toast.makeText(
                                        context,
                                        L10n.pick(lang, "✓ تم حفظ الشهادة الرسمية بالمعرض (Pictures/NOOR)", "✓ Official certificate saved to Gallery (Pictures/NOOR)"),
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                                .onFailure {
                                    Toast.makeText(context, L10n.pick(lang, "تعذّر الحفظ في المعرض", "Could not save to gallery"), Toast.LENGTH_SHORT).show()
                                }
                        },
                        modifier = Modifier
                            .weight(0.85f)
                            .height(50.dp)
                            .testTag("cert_studio_save_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(L10n.pick(lang, "حفظ بالمعرض", "Save"), fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (crownedWinners.isNotEmpty()) {
                item {
                    LiquidGlassCard(goldBorder = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = noorColors.goldAccent)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = L10n.pick(lang, "الفائزون المتوّجون (${crownedWinners.size}) — تحميل فوري", "Crowned Winners (${crownedWinners.size}) — Quick Load"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = noorColors.goldAccent
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            crownedWinners.take(8).forEach { entry ->
                                val rankText = if (entry.awardRank > 0) GrandCompetitionEngine.formatRankLabelAr(entry.awardRank) else "فائز رسمي 👑"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                        .border(1.dp, GoldPrimary.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                        .clickable {
                                            selectedCategory = CertificateCategory.COMPETITION_PASS
                                            recipientName = entry.contestantName
                                            achievementTitle = entry.competitionTitleAr.ifBlank { CertificateCategory.COMPETITION_PASS.defaultTitleAr }
                                            detailLine = entry.awardRewardText.ifBlank { entry.gradeLabelAr.ifBlank { CertificateCategory.COMPETITION_PASS.defaultDetailAr } }
                                            scoreBadge = "${entry.scorePercent}% (${entry.correctCount}/${entry.totalQuestions})"
                                            rankLabel = rankText
                                            serialCode = NoorCertificateRenderer.generateEntrySerialCode(entry.id)
                                        }
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${entry.contestantName} · $rankText", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${entry.competitionTitleAr} · ${entry.scorePercent}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = noorColors.emeraldAccent
                                        )
                                    }
                                    Text(
                                        text = L10n.pick(lang, "تعبئة ←", "Load →"),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = noorColors.goldAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                LiquidGlassCard {
                    Text(
                        text = L10n.pick(lang, "نوع الشهادة", "Certificate Type"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CertificateCategory.entries, key = { it.key }) { cat ->
                            LiquidGlassChip(
                                label = L10n.pick(lang, cat.badgeAr, cat.badgeEn),
                                selected = selectedCategory == cat,
                                onClick = {
                                    selectedCategory = cat
                                    achievementTitle = L10n.pick(lang, cat.defaultTitleAr, cat.defaultTitleEn)
                                    detailLine = L10n.pick(lang, cat.defaultDetailAr, cat.defaultDetailEn)
                                }
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = L10n.pick(lang, "التصميم الملكي", "Royal Theme"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(8.dp))
                    RoyalThemePickerRow(selectedTheme = selectedTheme, onSelect = { selectedTheme = it })

                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = recipientName,
                        onValueChange = { recipientName = it },
                        label = { Text(L10n.pick(lang, "اسم الفائز على الشهادة", "Winner Name")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = achievementTitle,
                        onValueChange = { achievementTitle = it },
                        label = { Text(L10n.pick(lang, "عنوان المسابقة / التكريم", "Competition / Award Title")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = scoreBadge,
                            onValueChange = { scoreBadge = it },
                            label = { Text(L10n.pick(lang, "النتيجة / التقدير", "Score / Grade")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = rankLabel,
                            onValueChange = { rankLabel = it },
                            label = { Text(L10n.pick(lang, "الرتبة / المركز", "Winner Rank")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = detailLine,
                        onValueChange = { detailLine = it },
                        label = { Text(L10n.pick(lang, "عبارة التكريم / المكافأة", "Commendation / Reward")) },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

fun buildOfficialWinnerSpec(
    entry: CompetitionEntryDoc,
    theme: CertificateTheme,
    channelUrl: String,
    isArabic: Boolean
): NoorCertificateSpec {
    val rankLabel = if (entry.awardRank > 0) {
        GrandCompetitionEngine.formatRankLabelAr(entry.awardRank)
    } else {
        if (isArabic) "فائز رسمي معتمد 👑" else "Official Crowned Winner 👑"
    }
    val detail = buildString {
        if (entry.awardRewardText.isNotBlank()) {
            append(if (isArabic) "الجائزة المعتمدة: ${entry.awardRewardText}" else "Official Award: ${entry.awardRewardText}")
        } else if (entry.gradeLabelAr.isNotBlank()) {
            append(entry.gradeLabelAr)
        } else {
            append(if (isArabic) CertificateCategory.COMPETITION_PASS.defaultDetailAr else CertificateCategory.COMPETITION_PASS.defaultDetailEn)
        }
    }
    return NoorCertificateSpec(
        recipientName = entry.contestantName.ifBlank { if (isArabic) "فائز نور" else "NOOR Winner" },
        category = CertificateCategory.COMPETITION_PASS,
        achievementTitle = entry.competitionTitleAr.ifBlank { CertificateCategory.COMPETITION_PASS.defaultTitleAr },
        detailLine = detail,
        scoreBadge = "${entry.scorePercent}% (${entry.correctCount}/${entry.totalQuestions})",
        rankLabel = rankLabel,
        city = entry.city,
        dateText = NoorCertificateRenderer.formatTodayDate(isArabic),
        serialCode = NoorCertificateRenderer.generateEntrySerialCode(entry.id),
        channelUrl = channelUrl,
        theme = theme,
        isArabic = isArabic
    )
}

@Composable
fun RoyalCertificatePreviewCard(
    spec: NoorCertificateSpec,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val t = spec.theme
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 11.2f)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(t.bgTop), Color(t.bgMid), Color(t.bgBottom))
                )
            )
            .border(2.2.dp, Color(t.gold), RoundedCornerShape(20.dp))
            .padding(10.dp)
            .testTag("certificate_live_preview")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(1.dp, Color(t.gold).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                        fontFamily = AmiriFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = Color(t.gold)
                    )
                    Spacer(Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(t.gold).copy(alpha = 0.16f))
                            .border(1.dp, Color(t.gold).copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = L10n.pick(lang, spec.category.badgeAr, spec.category.badgeEn),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(t.gold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = spec.recipientName,
                        fontFamily = AmiriFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = Color(t.gold),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = spec.achievementTitle,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(t.primaryText),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (spec.scoreBadge.isNotBlank()) {
                            Text(
                                text = spec.scoreBadge,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(t.primaryText),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(t.gold).copy(alpha = 0.18f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (spec.rankLabel.isNotBlank()) {
                            Text(
                                text = spec.rankLabel,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(t.gold),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(t.gold).copy(alpha = 0.14f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = spec.dateText, fontSize = 9.sp, color = Color(t.secondaryText))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Verified, contentDescription = null, tint = Color(t.gold), modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = L10n.pick(lang, "نُور · معتمد من الإدارة", "NOOR · Admin Verified"),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(t.gold)
                        )
                    }
                    Text(text = spec.serialCode, fontSize = 9.sp, color = Color(t.secondaryText))
                }
            }
        }
    }
}

@Composable
fun RoyalThemePickerRow(
    selectedTheme: CertificateTheme,
    onSelect: (CertificateTheme) -> Unit
) {
    val lang = LocalAppLanguage.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CertificateTheme.entries.forEach { theme ->
            val isSel = selectedTheme == theme
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(theme.bgTop))
                    .border(
                        if (isSel) 2.2.dp else 1.dp,
                        if (isSel) GoldPrimary else Color(theme.gold).copy(alpha = 0.4f),
                        RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelect(theme) }
                    .padding(vertical = 10.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color(theme.gold))
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = L10n.pick(lang, theme.titleAr, theme.titleEn),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(theme.primaryText),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
