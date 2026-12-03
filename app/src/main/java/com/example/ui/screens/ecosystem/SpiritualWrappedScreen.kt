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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.HadithMemorizationStore
import com.example.domain.certificates.CertificateTheme
import com.example.domain.certificates.NoorCertificateRenderer
import com.example.domain.certificates.SpiritualWrappedSpec
import com.example.domain.model.AppLanguage
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.NoorScreenHeader
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.viewmodel.NoorViewModel
import com.example.widgets.DailyNoorWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SpiritualWrappedScreen(
    viewModel: NoorViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    val isAr = lang == AppLanguage.ARABIC
    val scope = rememberCoroutineScope()

    val stats by viewModel.statsSummary.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val globalConfig by viewModel.globalAppConfig.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()

    var periodIndex by remember { mutableIntStateOf(0) } // 0 = Weekly (7d), 1 = Monthly (30d)
    var selectedTheme by remember { mutableStateOf(CertificateTheme.EMERALD_ROYAL) }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }
    var isExporting by remember { mutableStateOf(false) }

    val hadithMemorizedCount = remember { HadithMemorizationStore.load(context).memorizedIds.size }
    val widgetTasbihToday = remember { DailyNoorWidgetProvider.getTodayWidgetTasbihCount(context) }

    val spec = remember(stats, periodIndex, selectedTheme, prefs, currentUser, globalConfig, lang) {
        val windowDays = if (periodIndex == 0) 7 else 30
        val slice = stats.recentActivities.take(windowDays)
        val prayers = slice.sumOf { it.prayersCompletedCount }
        val verses = slice.sumOf { it.quranVersesRead }
        val tasbih = slice.sumOf { it.tasbihCount } + widgetTasbihToday
        val adhkarDays = slice.count { it.adhkarCompleted > 0 }
        val streak = stats.currentStreakDays

        val (quoteAr, quoteEn) = when {
            verses >= 100 -> "«اقْرَؤُوا القُرْآنَ فَإِنَّهُ يَأْتِي يَوْمَ القِيَامَةِ شَفِيعًا لِأَصْحَابِهِ»" to
                "\"Recite the Quran, for it will come as an intercessor for its companions on the Day of Resurrection.\""
            prayers >= 25 -> "«أَرَأَيْتُمْ لَوْ أَنَّ نَهْرًا بِبَابِ أَحَدِكُمْ يَغْتَسِلُ فِيهِ كُلَّ يَوْمٍ خَمْسًا»" to
                "\"The five daily prayers wash away sins like a flowing river at one's doorstep.\""
            tasbih >= 300 -> "﴿ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ ﴾" to
                "\"Unquestionably, by the remembrance of Allah hearts are assured.\""
            else -> "«أَحَبُّ الأَعْمَالِ إِلَى اللَّهِ تَعَالَى أَدْوَمُهَا وَإِنْ قَلَّ»" to
                "\"The most beloved deeds to Allah are the most consistent, even if small.\""
        }

        val todayFmt = NoorCertificateRenderer.formatTodayDate(lang)
        val displayName = prefs.userName.ifBlank { currentUser?.displayName.orEmpty() }
        SpiritualWrappedSpec(
            userName = displayName,
            periodTitleAr = if (periodIndex == 0) "التقرير الإيماني الأسبوعي" else "الحصاد الإيماني الشهري",
            periodTitleEn = if (periodIndex == 0) "Weekly Spiritual Wrapped" else "Monthly Spiritual Wrapped",
            prayersCompleted = prayers,
            versesRead = verses,
            tasbihTotal = tasbih,
            adhkarDays = adhkarDays,
            hadithMemorized = hadithMemorizedCount,
            streakDays = streak,
            highlightQuoteAr = quoteAr,
            highlightQuoteEn = quoteEn,
            dateRangeLabel = if (periodIndex == 0) {
                L10n.pick(lang, "آخر ٧ أيام · $todayFmt", "Last 7 Days · $todayFmt", "So'nggi 7 kun · $todayFmt", "Последние 7 дней · $todayFmt")
            } else {
                L10n.pick(lang, "آخر ٣٠ يوماً · $todayFmt", "Last 30 Days · $todayFmt", "So'nggi 30 kun · $todayFmt", "Последние 30 дней · $todayFmt")
            },
            channelUrl = globalConfig.updateChannelUrl.ifBlank { "https://t.me/Noor_ui" },
            theme = selectedTheme,
            isArabic = isAr,
            language = lang
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("spiritual_wrapped_screen")
    ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "التقرير الإيماني (حصاد العبادة)", "Spiritual Wrapped Report"),
            subtitle = L10n.pick(
                lang,
                "ملخص أسبوعي وشهري فاخر لعبادتك قابل للحفظ والمشاركة كصورة PNG",
                "Shareable weekly & monthly worship milestone card"
            ),
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (feedbackBanner != null) {
                item {
                    LiquidGlassCard(goldBorder = true, contentPadding = PaddingValues(12.dp), onClick = { feedbackBanner = null }) {
                        Text(
                            text = feedbackBanner.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = noorColors.goldAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Period Selector (Weekly vs Monthly)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidGlassChip(
                        label = L10n.pick(lang, "التقرير الأسبوعي (٧ أيام)", "Weekly (7 Days)"),
                        selected = periodIndex == 0,
                        onClick = { periodIndex = 0 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wrapped_period_weekly")
                    )
                    LiquidGlassChip(
                        label = L10n.pick(lang, "الحصاد الشهري (٣٠ يوماً)", "Monthly (30 Days)"),
                        selected = periodIndex == 1,
                        onClick = { periodIndex = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wrapped_period_monthly")
                    )
                }
            }

            // Theme Picker
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CertificateTheme.entries) { theme ->
                        LiquidGlassChip(
                            label = L10n.pick(lang, theme.titleAr, theme.titleEn),
                            selected = selectedTheme == theme,
                            onClick = { selectedTheme = theme }
                        )
                    }
                }
            }

            // Live Luxury Wrapped Preview Card
            item {
                val bgGradient = Brush.linearGradient(
                    listOf(Color(selectedTheme.bgTop), Color(selectedTheme.bgMid), Color(selectedTheme.bgBottom))
                )
                val goldColor = Color(selectedTheme.gold)
                val primaryTextColor = Color(selectedTheme.primaryText)
                val secondaryTextColor = Color(selectedTheme.secondaryText)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(bgGradient)
                        .border(2.dp, goldColor.copy(alpha = 0.85f), RoundedCornerShape(26.dp))
                        .padding(18.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                            fontFamily = AmiriFontFamily,
                            color = goldColor,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = L10n.pick(lang, spec.periodTitleAr, spec.periodTitleEn),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = primaryTextColor,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = buildString {
                                if (spec.userName.isNotBlank()) append("${spec.userName} · ")
                                append(spec.dateRangeLabel)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = goldColor
                        )

                        Spacer(Modifier.height(16.dp))
                        val cards = listOf(
                            Triple(
                                "🕌 " + L10n.pick(lang, "الصلوات", "Prayers", "Namozlar", "Намазы"),
                                "${spec.prayersCompleted}",
                                L10n.pick(lang, "صلاة مؤداة", "Logged", "O'qildi", "Выполнено")
                            ),
                            Triple(
                                "📖 " + L10n.pick(lang, "القرآن", "Quran", "Qur'on", "Коран"),
                                "${spec.versesRead}",
                                L10n.pick(lang, "آية متلوة", "Verses", "Oyat", "Аятов")
                            ),
                            Triple(
                                "📿 " + L10n.pick(lang, "التسبيح", "Tasbih", "Tasbeh", "Тасбих"),
                                "${spec.tasbihTotal}",
                                L10n.pick(lang, "تسبيحة", "Dhikr", "Zikr", "Зикров")
                            ),
                            Triple(
                                "☀️ " + L10n.pick(lang, "الأذكار", "Adhkar", "Azkor", "Азкары"),
                                "${spec.adhkarDays}",
                                L10n.pick(lang, "يوم محافظ", "Days", "Kun", "Дней")
                            ),
                            Triple(
                                "📚 " + L10n.pick(lang, "الصحيحين", "Sahihain", "Sahihayn", "Сахихайн"),
                                "${spec.hadithMemorized}",
                                L10n.pick(lang, "حديث محفوظ", "Hadiths", "Hadis", "Хадисов")
                            ),
                            Triple(
                                "🔥 " + L10n.pick(lang, "الالتزام", "Streak", "Barqarorlik", "Серия"),
                                "${spec.streakDays}",
                                L10n.pick(lang, "يوم متواصل", "Days", "Kun ketma-ket", "Дней подряд")
                            )
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            cards.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { (title, num, unit) ->
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(goldColor.copy(alpha = 0.13f))
                                                .border(1.dp, goldColor.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                                                .padding(vertical = 12.dp, horizontal = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(title, style = MaterialTheme.typography.labelMedium, color = secondaryTextColor)
                                            Spacer(Modifier.height(4.dp))
                                            Text(num, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = goldColor)
                                            Text(unit, style = MaterialTheme.typography.labelSmall, color = primaryTextColor)
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(goldColor.copy(alpha = 0.12f))
                                .border(1.dp, goldColor.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = L10n.pick(lang, spec.highlightQuoteAr, spec.highlightQuoteEn),
                                fontFamily = AmiriFontFamily,
                                style = MaterialTheme.typography.titleMedium,
                                color = primaryTextColor,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Share & Save Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (isExporting) return@Button
                            isExporting = true
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    val bmp = NoorCertificateRenderer.renderSpiritualWrappedBitmap(context, spec)
                                    val caption = when (lang) {
                                        AppLanguage.ARABIC -> "✨ ${spec.periodTitleAr} من تطبيق نُور (NOOR) — نسأل الله القبول والثبات 🤲\n📲 ${spec.channelUrl}"
                                        AppLanguage.UZBEK -> "✨ ${L10n.pick(lang, spec.periodTitleAr, spec.periodTitleEn)} — NOOR ilovasi 🤲\n📲 ${spec.channelUrl}"
                                        AppLanguage.RUSSIAN -> "✨ ${L10n.pick(lang, spec.periodTitleAr, spec.periodTitleEn)} из приложения NOOR 🤲\n📲 ${spec.channelUrl}"
                                        AppLanguage.ENGLISH -> "✨ My ${spec.periodTitleEn} from NOOR App 🤲\n📲 ${spec.channelUrl}"
                                    }
                                    NoorCertificateRenderer.shareImageBitmap(context, bmp, "noor_wrapped", caption)
                                }
                                isExporting = false
                                if (res.isFailure) {
                                    feedbackBanner = res.exceptionOrNull()?.message
                                }
                            }
                        },
                        enabled = !isExporting,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        modifier = Modifier
                            .weight(1.25f)
                            .height(50.dp)
                            .testTag("share_wrapped_png_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(L10n.pick(lang, "مشاركة البطاقة PNG", "Share Card PNG"), fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            if (isExporting) return@OutlinedButton
                            isExporting = true
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    val bmp = NoorCertificateRenderer.renderSpiritualWrappedBitmap(context, spec)
                                    NoorCertificateRenderer.saveImageToGallery(context, bmp, "NOOR_Wrapped")
                                }
                                isExporting = false
                                feedbackBanner = res.fold(
                                    onSuccess = {
                                        L10n.pick(
                                            lang,
                                            "تم حفظ التقرير الإيماني بجودة فائقة في معرض الصور ✓",
                                            "Saved HD Wrapped report to Gallery ✓",
                                            "Yuqori sifatli hisobot galereyaga saqlandi ✓",
                                            "Отчёт в HD сохранён в галерею ✓"
                                        )
                                    },
                                    onFailure = { it.message ?: L10n.pick(lang, "تعذّر الحفظ", "Save failed") }
                                )
                            }
                        },
                        enabled = !isExporting,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("save_wrapped_png_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(L10n.pick(lang, "حفظ HD", "Save HD"), fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Helpful note
            item {
                LiquidGlassCard(contentPadding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = noorColors.goldAccent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = L10n.pick(
                                lang,
                                "تُحسب جميع أرقام التقرير الإيماني من سجلك الحقيقي اليومي للصلوات والقرآن والأذكار والتسبيح وحفظ الصحيحين دون أي بيانات وهمية.",
                                "All metrics are calculated directly from your real logged prayers, Quran reading, Adhkar, Tasbih, and Hadith memorization."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
