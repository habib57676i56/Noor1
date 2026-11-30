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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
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
import com.example.ui.theme.SemanticSuccess
import com.example.viewmodel.EcosystemViewModel
import com.example.viewmodel.NoorViewModel

/**
 * Luxury Shareable Certificates Studio:
 * - Auto-imports passed Grand Competition entries for 1-tap official certificate export.
 * - Allows creating custom royal certificates for Quran Khatm, Sahihain Hadith Hifz,
 *   Tajweed Mastery, and Daily Adhkar consistency — saved to Gallery or shared as PNG!
 */
@Composable
fun NoorCertificatesStudioScreen(
    viewModel: NoorViewModel,
    ecosystemViewModel: EcosystemViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val isAr = lang == AppLanguage.ARABIC
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val globalConfig by viewModel.globalAppConfig.collectAsStateWithLifecycle()
    val myCompetitionEntries by ecosystemViewModel.myCompetitionEntries.collectAsStateWithLifecycle()

    val passedEntries = remember(myCompetitionEntries) {
        myCompetitionEntries.filter { it.resultStatus == "PASSED" }
    }
    val channelUrl = remember(globalConfig.updateChannelUrl) {
        AppVersionGate.resolveSafeUpdateUrl(globalConfig.updateChannelUrl)
    }

    val defaultName = remember(prefs.userName, currentUser?.displayName) {
        prefs.userName.ifBlank { currentUser?.displayName.orEmpty() }.ifBlank {
            if (isAr) "طالب العلم المتميّز" else "Distinguished Scholar"
        }
    }

    var selectedCategory by remember { mutableStateOf(CertificateCategory.COMPETITION_PASS) }
    var selectedTheme by remember { mutableStateOf(CertificateTheme.EMERALD_ROYAL) }
    var recipientName by remember { mutableStateOf(defaultName) }
    var achievementTitle by remember { mutableStateOf(if (isAr) selectedCategory.defaultTitleAr else selectedCategory.defaultTitleEn) }
    var detailLine by remember { mutableStateOf(if (isAr) selectedCategory.defaultDetailAr else selectedCategory.defaultDetailEn) }
    var scoreBadge by remember { mutableStateOf(if (isAr) "النتيجة: ٩٥٪ · ممتاز" else "Score: 95% · Distinction") }
    var rankLabel by remember { mutableStateOf(if (isAr) "المركز الأول 🥇" else "1st Place 🥇") }

    val activeSpec = remember(recipientName, selectedCategory, achievementTitle, detailLine, scoreBadge, rankLabel, selectedTheme, prefs.cityNameAr, channelUrl, isAr) {
        NoorCertificateSpec(
            recipientName = recipientName,
            category = selectedCategory,
            achievementTitle = achievementTitle,
            detailLine = detailLine,
            scoreBadge = scoreBadge,
            rankLabel = rankLabel,
            city = if (isAr) prefs.cityNameAr else prefs.cityNameEn,
            dateText = NoorCertificateRenderer.formatTodayDate(isAr),
            serialCode = NoorCertificateRenderer.generateSerialCode(),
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
            title = L10n.pick(lang, "استوديو الشهادات الرسمية 🏆", "Official Certificates Studio 🏆"),
            subtitle = L10n.pick(
                lang,
                "أصدر شهادات نجاح وختم وحفظ فخمة باسمك وشاركها كصورة عالية الدقة",
                "Generate luxury personalized achievement certificates to save & share"
            ),
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Live Royal Certificate Preview Card
            item {
                val t = selectedTheme
                Box(
                    modifier = Modifier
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
                                        text = L10n.pick(lang, selectedCategory.badgeAr, selectedCategory.badgeEn),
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
                                    text = recipientName.ifBlank { defaultName },
                                    fontFamily = AmiriFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                    color = Color(t.gold),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = achievementTitle,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(t.primaryText),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (scoreBadge.isNotBlank()) {
                                        Text(
                                            text = scoreBadge,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(t.primaryText),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(t.gold).copy(alpha = 0.18f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (rankLabel.isNotBlank()) {
                                        Text(
                                            text = rankLabel,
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
                                Text(
                                    text = activeSpec.dateText,
                                    fontSize = 9.sp,
                                    color = Color(t.secondaryText)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = Color(t.gold), modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = L10n.pick(lang, "نُور · معتمد", "NOOR · Verified"),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(t.gold)
                                    )
                                }
                                Text(
                                    text = activeSpec.serialCode,
                                    fontSize = 9.sp,
                                    color = Color(t.secondaryText)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Primary Export & Share Actions
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val bmp = NoorCertificateRenderer.renderCertificateBitmap(context, activeSpec)
                            val caption = L10n.pick(
                                lang,
                                "🏆 بفضل الله حصلت على شهادة «${activeSpec.achievementTitle}» من تطبيق نور الإسلامي!\nحمّل تطبيق نور مجاناً: $channelUrl",
                                "🏆 Alhamdulillah! Earned my '${activeSpec.achievementTitle}' certificate on NOOR!\nDownload NOOR free: $channelUrl"
                            )
                            NoorCertificateRenderer.shareImageBitmap(context, bmp, "noor_cert", caption)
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
                        Text(L10n.pick(lang, "مشاركة الشهادة", "Share PNG"), fontWeight = FontWeight.ExtraBold)
                    }
                    OutlinedButton(
                        onClick = {
                            val bmp = NoorCertificateRenderer.renderCertificateBitmap(context, activeSpec)
                            NoorCertificateRenderer.saveImageToGallery(context, bmp, "NOOR_Certificate")
                                .onSuccess {
                                    Toast.makeText(
                                        context,
                                        L10n.pick(lang, "✓ تم حفظ الشهادة بجودة عالية في المعرض (Pictures/NOOR)", "✓ Saved high-res certificate to Gallery (Pictures/NOOR)"),
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                                .onFailure {
                                    Toast.makeText(context, L10n.pick(lang, "تعذّر الحفظ في المعرض", "Could not save to gallery"), Toast.LENGTH_SHORT).show()
                                }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("cert_studio_save_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(L10n.pick(lang, "حفظ في المعرض", "Save Gallery"), fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 3. Auto-Imported Passed Grand Competitions (1-Tap Load)
            if (passedEntries.isNotEmpty()) {
                item {
                    LiquidGlassCard(goldBorder = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = GoldPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = L10n.pick(lang, "شهاداتك من المسابقات الكبرى (${passedEntries.size})", "Your Passed Competitions (${passedEntries.size})"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = GoldPrimary
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            passedEntries.take(5).forEach { entry ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White.copy(alpha = 0.06f))
                                        .border(1.dp, SemanticSuccess.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                        .clickable {
                                            selectedCategory = CertificateCategory.COMPETITION_PASS
                                            recipientName = entry.contestantName.ifBlank { defaultName }
                                            achievementTitle = entry.competitionTitleAr.ifBlank { CertificateCategory.COMPETITION_PASS.defaultTitleAr }
                                            detailLine = entry.gradeLabelAr.ifBlank { CertificateCategory.COMPETITION_PASS.defaultDetailAr }
                                            scoreBadge = "${entry.scorePercent}% (${entry.correctCount}/${entry.totalQuestions})"
                                            rankLabel = if (entry.awardRank > 0) GrandCompetitionEngine.formatRankLabelAr(entry.awardRank)
                                            else L10n.pick(lang, "ناجح معتمد ✓", "Official Pass ✓")
                                        }
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.competitionTitleAr, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${entry.contestantName} · ${entry.scorePercent}% · ${entry.gradeLabelAr}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SemanticSuccess
                                        )
                                    }
                                    Text(
                                        text = L10n.pick(lang, "تحميل ←", "Load →"),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = GoldPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Category & Royal Theme Picker + Editable Fields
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
                                    achievementTitle = if (isAr) cat.defaultTitleAr else cat.defaultTitleEn
                                    detailLine = if (isAr) cat.defaultDetailAr else cat.defaultDetailEn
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
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CertificateTheme.entries.forEach { theme ->
                            val isSel = selectedTheme == theme
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(theme.bgTop))
                                    .border(if (isSel) 2.2.dp else 1.dp, if (isSel) GoldPrimary else Color(theme.gold).copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                    .clickable { selectedTheme = theme }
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

                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = recipientName,
                        onValueChange = { recipientName = it },
                        label = { Text(L10n.pick(lang, "الاسم على الشهادة", "Recipient Name")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = achievementTitle,
                        onValueChange = { achievementTitle = it },
                        label = { Text(L10n.pick(lang, "عنوان الإنجاز / المسابقة", "Achievement / Contest Title")) },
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
                            label = { Text(L10n.pick(lang, "الرتبة / الوسام", "Rank / Medal")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = detailLine,
                        onValueChange = { detailLine = it },
                        label = { Text(L10n.pick(lang, "عبارة التقدير / الدعاء", "Commendation / Dua Line")) },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
