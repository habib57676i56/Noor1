package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.quran.QuranTopicsCatalog
import com.example.ui.components.Icon
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.NoorScreenHeader
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.viewmodel.NoorViewModel

/**
 * Curated Quran Topics Explorer with instant filter pills, direct Mushaf jump, and one-tap recitation.
 */
@Composable
fun QuranTopicsScreen(
    viewModel: NoorViewModel,
    onOpenInMushaf: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onBack: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    val topics = remember { QuranTopicsCatalog.topics }
    var selectedTopicId by remember { mutableStateOf(topics.first().id) }
    val activeTopic = remember(selectedTopicId) {
        topics.firstOrNull { it.id == selectedTopicId } ?: topics.first()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("quran_topics_screen"),
        contentPadding = PaddingValues(bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NoorScreenHeader(
                title = L10n.pick(lang, "آيات حسب الموضوع", "Verses by Topic"),
                subtitle = L10n.pick(lang, "انتقل فوراً لآيات الطمأنينة والرزق والصبر والدعاء", "Instant access to peace, provision, patience & du'a verses"),
                onBack = onBack
            )
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(topics, key = { it.id }) { topic ->
                    LiquidGlassChip(
                        label = L10n.pick(lang, topic.titleAr, topic.titleEn),
                        selected = topic.id == activeTopic.id,
                        onClick = { selectedTopicId = topic.id },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("quran_topic_chip_${topic.id}")
                    )
                }
            }
        }

        item {
            Text(
                text = L10n.pick(lang, activeTopic.subtitleAr, activeTopic.subtitleEn),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 18.dp)
            )
        }

        items(activeTopic.verses, key = { "${it.surahNumber}:${it.ayahNumber}" }) { verse ->
            LiquidGlassCard(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .testTag("quran_topic_verse_${verse.surahNumber}_${verse.ayahNumber}"),
                goldBorder = true,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = L10n.pick(
                            lang,
                            "سورة ${verse.surahNameAr} · الآية ${verse.ayahNumber}",
                            "${verse.surahNameEn} · ${verse.surahNumber}:${verse.ayahNumber}"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = noorColors.goldAccent
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "﴿ ${verse.textAr} ﴾",
                    fontFamily = AmiriFontFamily,
                    fontSize = 23.sp,
                    lineHeight = 40.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = verse.textEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { onOpenInMushaf(verse.surahNumber, verse.ayahNumber) },
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldPrimary.copy(alpha = 0.24f),
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("topic_open_mushaf_${verse.surahNumber}_${verse.ayahNumber}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.MenuBook, null, tint = GoldBright, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = L10n.pick(lang, "افتح في المصحف", "Open Mushaf"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                    Surface(
                        onClick = { viewModel.playFullSurahWithReciter(verse.surahNumber) },
                        shape = RoundedCornerShape(14.dp),
                        color = GoldPrimary.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("topic_play_surah_${verse.surahNumber}_${verse.ayahNumber}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = GoldBright, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = L10n.pick(lang, "استمع للسورة", "Listen"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = GoldBright
                            )
                        }
                    }
                }
            }
        }
    }
}
