package com.example.ui.screens.ecosystem

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.HadithHifzProgress
import com.example.domain.hadith.HadithMemorizationTrack
import com.example.domain.hadith.HadithMotivationEngine
import com.example.domain.hadith.SahihHadithItem
import com.example.domain.hadith.SahihainHadithCatalog
import com.example.domain.model.AppLanguage
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.i18n.L10n
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.SemanticSuccess

@Composable
fun HadithMemorizationTab(
    lang: AppLanguage,
    progress: HadithHifzProgress,
    celebrationMessage: String?,
    onDismissCelebration: () -> Unit,
    onChangeDailyGoal: (Int) -> Unit,
    onOpenTrainer: (SahihHadithItem) -> Unit
) {
    val noorColors = LocalNoorColors.current
    var selectedFilter by remember { mutableStateOf("all") }

    val rank = remember(progress.memorizedIds.size) {
        HadithMotivationEngine.resolveRank(progress.memorizedIds.size)
    }
    val encouragement = remember(progress.memorizedIds.size, progress.totalXp, lang) {
        HadithMotivationEngine.encouragementFor(lang, progress.memorizedIds.size + progress.streakDays)
    }

    val combinedPool = remember(progress.customSavedHadiths) {
        val curatedIds = SahihainHadithCatalog.curatedMemorizationHadiths.map { it.id }.toSet()
        progress.customSavedHadiths.filterNot { it.id in curatedIds } + SahihainHadithCatalog.curatedMemorizationHadiths
    }

    val filteredHadiths = remember(combinedPool, selectedFilter, progress.memorizedIds, progress.customSavedHadiths) {
        when (selectedFilter) {
            "all" -> combinedPool
            "memorized" -> combinedPool.filter { it.id in progress.memorizedIds }
            "custom" -> progress.customSavedHadiths
            else -> combinedPool.filter { it.track.key == selectedFilter }
        }
    }

    val dailyRatio = (progress.todayMemorizedCount.toFloat() / progress.dailyGoal.coerceAtLeast(1).toFloat())
        .coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("hadith_memorization_tab"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Warm Celebration Banner after completing a Hadith
        item {
            AnimatedVisibility(visible = !celebrationMessage.isNullOrBlank()) {
                LiquidGlassCard(
                    strong = true,
                    goldBorder = true,
                    onClick = onDismissCelebration
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = GoldPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = celebrationMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = SemanticSuccess,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Gentle Motivation & Spiritual Rank Dashboard Card
        item {
            LiquidGlassCard(strong = true, goldBorder = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${rank.emoji} " + when (lang) {
                                AppLanguage.ARABIC -> rank.titleAr
                                AppLanguage.ENGLISH -> rank.titleEn
                                AppLanguage.UZBEK -> rank.titleUz
                                AppLanguage.RUSSIAN -> rank.titleRu
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = noorColors.goldAccent
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = L10n.pick(
                                lang,
                                "محفوظاتك: ${progress.memorizedIds.size} حديث · ${progress.totalXp} نقطة نور",
                                "Memorized: ${progress.memorizedIds.size} Hadiths · ${progress.totalXp} XP"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(GoldPrimary.copy(alpha = 0.16f))
                            .border(1.dp, GoldPrimary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = GoldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = L10n.pick(lang, "${progress.streakDays} يوم", "${progress.streakDays}d"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = noorColors.goldAccent
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Gentle Prophetic Motivation Quote
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(EmeraldPrimary.copy(alpha = 0.12f))
                        .padding(10.dp)
                ) {
                    Text(
                        text = encouragement,
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Gentle Daily Goal Progress + Pace Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = L10n.pick(
                            lang,
                            "وردك اللطيف اليوم: ${progress.todayMemorizedCount} / ${progress.dailyGoal}",
                            "Today's Gentle Goal: ${progress.todayMemorizedCount} / ${progress.dailyGoal}"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1, 2, 3).forEach { goalVal ->
                            LiquidGlassChip(
                                label = "$goalVal",
                                selected = progress.dailyGoal == goalVal,
                                onClick = { onChangeDailyGoal(goalVal) }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { dailyRatio },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp)),
                    color = if (dailyRatio >= 1f) SemanticSuccess else GoldPrimary
                )
            }
        }

        // Thematic Track Filters
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    LiquidGlassChip(
                        label = L10n.pick(lang, "الكل (${combinedPool.size})", "All (${combinedPool.size})"),
                        selected = selectedFilter == "all",
                        onClick = { selectedFilter = "all" }
                    )
                }
                items(HadithMemorizationTrack.entries, key = { it.key }) { track ->
                    LiquidGlassChip(
                        label = when (lang) {
                            AppLanguage.ARABIC -> track.titleAr
                            AppLanguage.ENGLISH -> track.titleEn
                            AppLanguage.UZBEK -> track.titleUz
                            AppLanguage.RUSSIAN -> track.titleRu
                        },
                        selected = selectedFilter == track.key,
                        onClick = { selectedFilter = track.key }
                    )
                }
                item {
                    LiquidGlassChip(
                        label = L10n.pick(lang, "محفوظاتي (${progress.memorizedIds.size})", "Memorized (${progress.memorizedIds.size})"),
                        selected = selectedFilter == "memorized",
                        onClick = { selectedFilter = "memorized" }
                    )
                }
                if (progress.customSavedHadiths.isNotEmpty()) {
                    item {
                        LiquidGlassChip(
                            label = L10n.pick(lang, "قائمتي (${progress.customSavedHadiths.size})", "My List (${progress.customSavedHadiths.size})"),
                            selected = selectedFilter == "custom",
                            onClick = { selectedFilter = "custom" }
                        )
                    }
                }
            }
        }

        if (filteredHadiths.isEmpty()) {
            item {
                LiquidGlassCard {
                    Text(
                        text = L10n.pick(
                            lang,
                            "لم تحفظ أحاديث في هذا القسم بعد — اختر أي حديث لطيف وابدأ خطوتك الأولى 🌿",
                            "No Hadiths in this filter yet — pick any gentle Hadith and take your first step 🌿"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Curated & Saved Hadith Memorization Cards
        items(filteredHadiths, key = { "hifz_${it.id}" }) { item ->
            val isMemorized = item.id in progress.memorizedIds
            val stars = progress.masteryStars[item.id] ?: 0
            LiquidGlassCard(
                goldBorder = isMemorized,
                onClick = { onOpenTrainer(item) },
                modifier = Modifier.testTag("hadith_hifz_card_${item.id}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (isMemorized) Icons.Rounded.CheckCircle else Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = if (isMemorized) SemanticSuccess else noorColors.goldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = item.sourceCitation(lang),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isMemorized) SemanticSuccess else noorColors.goldAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (stars > 0) {
                        Row {
                            repeat(3) { sIdx ->
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = if (sIdx < stars) GoldPrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(EmeraldPrimary.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = L10n.pick(lang, item.difficulty.labelAr, item.difficulty.labelEn),
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = L10n.pick(lang, item.titleAr, item.titleEn),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = item.arabicText,
                    fontFamily = AmiriFontFamily,
                    fontSize = 19.sp,
                    lineHeight = 32.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                if (item.benefitAr.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = L10n.pick(lang, "🌿 ${item.benefitAr}", "🌿 ${item.benefitEn}"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = { onOpenTrainer(item) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isMemorized) EmeraldPrimary else GoldPrimary,
                        contentColor = if (isMemorized) Color.White else EmeraldDeep
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isMemorized) {
                            L10n.pick(lang, "مراجعة وتثبيت الحفظ ✨", "Review & Strengthen ✨")
                        } else {
                            L10n.pick(lang, "ابدأ الحفظ اللطيف ✨", "Start Gentle Memorization ✨")
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
