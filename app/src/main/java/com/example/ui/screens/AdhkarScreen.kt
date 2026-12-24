package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.Wc
import com.example.ui.components.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.catalog.AdhkarCatalog
import com.example.domain.model.AdhkarCategory
import com.example.security.BiometricCapability
import com.example.security.NoorBiometricLockManager
import com.example.security.PrivateDuaVault
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LivingSkyAmbientBackdrop
import com.example.ui.components.NoorScreenHeader
import com.example.ui.components.NoorSkyHarmonyStore
import com.example.ui.components.PrivateDuaVaultDialog
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.LocalNoorColors
import com.example.viewmodel.NoorViewModel

private object DailyQuickDhikrStore {
    private const val PREF = "noor_adhkar_quick_daily"
    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    fun loadCount(ctx: Context, id: String): Int =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt("${todayKey()}_$id", 0)
    fun saveCount(ctx: Context, id: String, count: Int) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putInt("${todayKey()}_$id", count).apply()
    }
}

private data class QuickAnchorDhikr(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val phraseAr: String,
    val target: Int
)

private val quickAnchorItems = listOf(
    QuickAnchorDhikr("q_baqiyat", "الباقيات الصالحات", "Enduring Good", "سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَلَا إِلَهَ إِلَّا اللَّهُ، وَاللَّهُ أَكْبَرُ", 33),
    QuickAnchorDhikr("q_istighfar", "الاستغفار اليومي", "Daily Istighfar", "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ", 100),
    QuickAnchorDhikr("q_salawat", "الصلاة على النبي ﷺ", "Salawat", "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ", 10),
    QuickAnchorDhikr("q_tahlil", "كلمة التوحيد", "Tahlil", "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ", 33)
)

@Composable
fun AdhkarScreen(
    viewModel: NoorViewModel,
    onOpenCategory: (String) -> Unit,
    onOpenSunnahFast: () -> Unit = {},
    onOpenRuqyah: () -> Unit = {},
    onOpenCrisisCalm: () -> Unit = {},
    onOpenForgottenSunnah: () -> Unit = {},
    onOpenTongueGuard: () -> Unit = {},
    onOpenWhiteDaysEve: () -> Unit = {},
    onOpenAdhkarFlow: () -> Unit = {}
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current
    val noorColors = LocalNoorColors.current
    val favoriteIds by viewModel.favoriteDhikrIds.collectAsStateWithLifecycle()
    val progressMap by viewModel.adhkarProgressMap.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var showFavoritesOnly by remember { mutableStateOf(false) }
    var showPrivateDuaVault by remember { mutableStateOf(false) }
    var showFastingDuaDialog by remember { mutableStateOf(false) }
    var quickCounts by remember {
        mutableStateOf(quickAnchorItems.associate { it.id to DailyQuickDhikrStore.loadCount(context, it.id) })
    }
    val savedVaultCount = remember(showPrivateDuaVault) { PrivateDuaVault.loadAll(context).size }

    val spotlightCategory = remember {
        val cal = Calendar.getInstance()
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        when {
            dow == Calendar.FRIDAY && hour in 9..17 -> AdhkarCategory.FRIDAY
            hour in 4..11 -> AdhkarCategory.MORNING
            hour in 12..14 -> AdhkarCategory.AFTER_PRAYER
            hour in 15..19 -> AdhkarCategory.EVENING
            else -> AdhkarCategory.SLEEP
        }
    }
    val spotlightItems = remember(spotlightCategory) { AdhkarCatalog.byCategory(spotlightCategory) }
    val spotlightDone = spotlightItems.count { progressMap[it.id]?.isCompleted == true }
    val spotlightProg = if (spotlightItems.isEmpty()) 0f else spotlightDone.toFloat() / spotlightItems.size

    val allItems = remember { AdhkarCatalog.allAdhkar }
    val matchingItems = remember(query, showFavoritesOnly, favoriteIds) {
        val base = if (showFavoritesOnly) allItems.filter { favoriteIds.contains(it.id) } else allItems
        val q = query.trim()
        if (q.isEmpty()) base else base.filter {
            it.textAr.contains(q, ignoreCase = true) ||
                it.meaningAr.contains(q, ignoreCase = true) ||
                it.meaningEn.contains(q, ignoreCase = true) ||
                it.transliteration.contains(q, ignoreCase = true) ||
                it.sourceAr.contains(q, ignoreCase = true) ||
                it.category.nameAr.contains(q, ignoreCase = true) ||
                it.category.nameEn.contains(q, ignoreCase = true)
        }
    }

    val totalCompletedToday = progressMap.values.count { it.isCompleted }
    val completedCategoriesToday = remember(progressMap) {
        AdhkarCategory.entries.count { category ->
            val items = AdhkarCatalog.byCategory(category)
            items.isNotEmpty() && items.all { progressMap[it.id]?.isCompleted == true }
        }
    }
    val masteryFraction = if (allItems.isEmpty()) 0f else (totalCompletedToday.toFloat() / allItems.size.toFloat()).coerceIn(0f, 1f)
    val animatedMastery by animateFloatAsState(
        targetValue = masteryFraction,
        animationSpec = tween(durationMillis = 550),
        label = "adhkarMasteryArc"
    )

    val openPrivateDuaVault: () -> Unit = {
        val lockSettings = NoorBiometricLockManager.ensureLoaded(context)
        if (lockSettings.requireBiometricNotes &&
            NoorBiometricLockManager.checkCapability(context) != BiometricCapability.UNAVAILABLE
        ) {
            NoorBiometricLockManager.authenticate(
                context = context,
                title = L10n.pick(lang, "خزنة دعائي الخاص", "Private Duas Vault"),
                subtitle = L10n.pick(lang, "تحقق لفتح أدعيتك المشفّرة", "Verify identity to unlock encrypted supplications"),
                cancelLabel = L10n.pick(lang, "إلغاء", "Cancel"),
                onSuccess = { showPrivateDuaVault = true },
                onError = { }
            )
        } else {
            showPrivateDuaVault = true
        }
    }

    val skyDashboard by viewModel.prayerDashboard.collectAsStateWithLifecycle()
    LaunchedEffect(context) { NoorSkyHarmonyStore.ensureLoaded(context) }
    val skyCardEnabled by NoorSkyHarmonyStore.cardGradientEnabled.collectAsStateWithLifecycle()
    val skyPreviewPrayer by NoorSkyHarmonyStore.previewPrayer.collectAsStateWithLifecycle()
    val effectiveSkyPrayer = skyPreviewPrayer ?: skyDashboard.nextPrayerInfo.nextPrayer

    Box(modifier = Modifier.fillMaxSize()) {
        LivingSkyAmbientBackdrop(
            prayer = effectiveSkyPrayer,
            enabled = skyCardEnabled
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("adhkar_screen")
        ) {
        NoorScreenHeader(
            title = L10n.pick(lang, "مكتبة الأذكار والأدعية", "Authentic Adhkar Library"),
            subtitle = L10n.pick(
                lang,
                "٢٤ قسماً موثقاً · ${allItems.size} ذكراً ودعاءً · أتممت اليوم $totalCompletedToday",
                "24 Verified Categories · ${allItems.size} Supplications · Completed today: $totalCompletedToday"
            ),
            trailing = {
                IconButton(onClick = { viewModel.resetTodayAdhkar() }) {
                    Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = "Reset today",
                        tint = noorColors.goldAccent
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clipToBounds(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Smart Time-of-Day Spotlight Banner
            item(key = "adhkar_time_spotlight") {
                LiquidGlassCard(
                    strong = true,
                    goldBorder = true,
                    onClick = { onOpenCategory(spotlightCategory.id) },
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.testTag("adhkar_time_spotlight_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(GoldPrimary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(categoryIcon(spotlightCategory), contentDescription = null, tint = noorColors.goldAccent, modifier = Modifier.size(26.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = L10n.pick(lang, "المناسب لهذا الوقت الآن ✨", "Recommended Right Now ✨"),
                                style = MaterialTheme.typography.labelSmall,
                                color = noorColors.emeraldAccent,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = L10n.pick(lang, spotlightCategory.nameAr, spotlightCategory.nameEn),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { spotlightProg },
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                                color = noorColors.goldAccent,
                                trackColor = noorColors.goldAccent.copy(alpha = 0.16f)
                            )
                        }
                        Text(
                            text = "$spotlightDone/${spotlightItems.size}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = noorColors.goldAccent
                        )
                    }
                }
            }

            // Instant Mood, Situation & Spiritual Companion Bar
            item(key = "adhkar_situation_chips") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        LiquidGlassChip(
                            label = L10n.pick(lang, "وضع القراءة المتواصلة", "Flow Mode"),
                            selected = true,
                            icon = Icons.Rounded.AutoAwesome,
                            onClick = onOpenAdhkarFlow
                        )
                    }
                    item {
                        LiquidGlassChip(
                            label = L10n.pick(lang, "الأيام البيض والصيام", "White Days & Fast"),
                            selected = false,
                            icon = Icons.Rounded.NightsStay,
                            onClick = onOpenSunnahFast
                        )
                    }
                    item {
                        LiquidGlassChip(
                            label = L10n.pick(lang, "ليلة ١٢ هجري", "Eve of 12th"),
                            selected = false,
                            icon = Icons.Rounded.AutoAwesome,
                            onClick = onOpenWhiteDaysEve
                        )
                    }
                    item {
                        LiquidGlassChip(
                            label = L10n.pick(lang, "دعاء الإفطار والسحور", "Iftar & Suhoor Dua"),
                            selected = false,
                            icon = Icons.Rounded.Restaurant,
                            onClick = { showFastingDuaDialog = true }
                        )
                    }
                    item {
                        LiquidGlassChip(
                            label = L10n.pick(lang, "الرقية الشرعية", "Ruqyah Shield"),
                            selected = false,
                            icon = Icons.Rounded.Shield,
                            onClick = onOpenRuqyah
                        )
                    }
                    item {
                        LiquidGlassChip(
                            label = L10n.pick(lang, "إسعاف السكينة", "Calm Kit"),
                            selected = false,
                            icon = Icons.Rounded.Spa,
                            onClick = onOpenCrisisCalm
                        )
                    }
                    item {
                        LiquidGlassChip(
                            label = L10n.pick(lang, "السنن المهجورة", "Forgotten Sunnahs"),
                            selected = false,
                            icon = Icons.Rounded.Star,
                            onClick = onOpenForgottenSunnah
                        )
                    }
                    item {
                        LiquidGlassChip(
                            label = L10n.pick(lang, "كفارة المجلس", "Tongue Guard"),
                            selected = false,
                            icon = Icons.Rounded.Healing,
                            onClick = onOpenTongueGuard
                        )
                    }
                    item {
                        LiquidGlassChip(
                            label = L10n.pick(lang, "الهمّ والكرب", "Anxiety Dua"),
                            selected = false,
                            icon = Icons.Rounded.Favorite,
                            onClick = { onOpenCategory(AdhkarCategory.ANXIETY.id) }
                        )
                    }
                }
            }

            // Quick-Tap Daily Anchor Dhikr Strip (persisted daily with haptics)
            item(key = "adhkar_quick_anchors") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = L10n.pick(lang, "أذكارك السريعة اليوم (اضغط للتسبيح)", "Quick Daily Anchors (Tap to Count)"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = noorColors.goldAccent
                    )
                    quickAnchorItems.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { anchor ->
                                val c = quickCounts[anchor.id] ?: 0
                                val done = c >= anchor.target
                                Surface(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        val next = c + 1
                                        quickCounts = quickCounts + (anchor.id to next)
                                        DailyQuickDhikrStore.saveCount(context, anchor.id, next)
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (done) EmeraldPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (done) EmeraldPrimary else noorColors.goldAccent.copy(alpha = 0.3f)
                                    ),
                                    modifier = Modifier.weight(1f).heightIn(min = 78.dp).testTag("quick_dhikr_${anchor.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = L10n.pick(lang, anchor.titleAr, anchor.titleEn),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (done) {
                                                Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "$c / ${anchor.target}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (done) EmeraldPrimary else noorColors.goldAccent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = {
                        Text(
                            L10n.pick(lang, "ابحث في جميع الأذكار والأدعية الموثقة...", "Search across all 24 verified categories..."),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiquidGlassChip(
                        label = L10n.pick(lang, "الأقسام (٢٤)", "Categories (24)"),
                        selected = !showFavoritesOnly,
                        onClick = { showFavoritesOnly = false }
                    )
                    LiquidGlassChip(
                        label = L10n.pick(lang, "المفضلة (${favoriteIds.size})", "Favorites (${favoriteIds.size})"),
                        selected = showFavoritesOnly,
                        icon = Icons.Rounded.Favorite,
                        onClick = { showFavoritesOnly = true }
                    )
                }
            }

            item {
                LiquidGlassCard(
                    goldBorder = completedCategoriesToday > 0,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.testTag("adhkar_mastery_halo_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(60.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val gold = noorColors.goldAccent
                            val emerald = noorColors.emeraldAccent
                            val trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeWidth = 5.5.dp.toPx()
                                drawArc(
                                    color = trackColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    brush = Brush.sweepGradient(listOf(gold, emerald, gold)),
                                    startAngle = -90f,
                                    sweepAngle = (360f * animatedMastery).coerceAtLeast(if (totalCompletedToday > 0) 10f else 0f),
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                            }
                            Text(
                                text = "${(masteryFraction * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = noorColors.goldAccent
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "هالة الإتقان اليومية ($completedCategoriesToday/٢٤ قسماً)",
                                    "Daily Mastery Halo ($completedCategoriesToday/24 categories)"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "أتممت $totalCompletedToday من ${allItems.size} ذكراً ودعاءً اليوم",
                                    "Completed $totalCompletedToday of ${allItems.size} supplications today"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(noorColors.emeraldAccent.copy(alpha = 0.13f))
                                    .border(
                                        1.dp,
                                        noorColors.emeraldAccent.copy(alpha = 0.4f),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable(onClick = openPrivateDuaVault)
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                    .testTag("adhkar_private_duas_btn"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = noorColors.emeraldAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = L10n.pick(
                                            lang,
                                            "خزنة دعائي الخاص المشفّرة",
                                            "Private Encrypted Duas Vault"
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = noorColors.emeraldAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = noorColors.goldAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "$savedVaultCount",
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

            if (query.isNotBlank() || showFavoritesOnly) {
                if (matchingItems.isEmpty()) {
                    item {
                        LiquidGlassCard(contentPadding = PaddingValues(24.dp)) {
                            Text(
                                text = L10n.pick(
                                    lang,
                                    if (showFavoritesOnly) "لا توجد أذكار في المفضلة بعد." else "لم يتم العثور على نتائج مطابقة.",
                                    if (showFavoritesOnly) "No favorite Adhkar saved yet." else "No matching supplications found."
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(matchingItems, key = { it.id }) { dhikr ->
                        val prog = progressMap[dhikr.id]?.currentCount ?: 0
                        val isFav = favoriteIds.contains(dhikr.id)
                        LiquidGlassCard(
                            onClick = { onOpenCategory(dhikr.category.id) },
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = L10n.pick(lang, dhikr.category.nameAr, dhikr.category.nameEn),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = noorColors.goldAccent,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(
                                    onClick = { viewModel.toggleFavoriteDhikr(dhikr.id) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = "Favorite",
                                        tint = if (isFav) noorColors.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = dhikr.textAr,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = L10n.pick(lang, "${dhikr.sourceAr} · ${dhikr.gradingAr} · ($prog/${dhikr.targetCount})", "${dhikr.sourceEn} · ${dhikr.gradingEn} · ($prog/${dhikr.targetCount})"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(AdhkarCategory.entries, key = { it.id }) { category ->
                    val catItems = AdhkarCatalog.byCategory(category)
                    val completedCount = catItems.count { progressMap[it.id]?.isCompleted == true }
                    val frac = if (catItems.isEmpty()) 0f else completedCount.toFloat() / catItems.size.toFloat()

                    LiquidGlassCard(
                        goldBorder = completedCount == catItems.size && catItems.isNotEmpty(),
                        onClick = { onOpenCategory(category.id) },
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.testTag("adhkar_cat_${category.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = categoryIcon(category),
                                    contentDescription = null,
                                    tint = noorColors.goldAccent
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = L10n.pick(lang, category.nameAr, category.nameEn),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "${catItems.size} أذكار موثقة · المكتمل اليوم $completedCount/${catItems.size}",
                                        "${catItems.size} authentic items · Done today $completedCount/${catItems.size}"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { frac },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = noorColors.goldAccent,
                                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }

    if (showPrivateDuaVault) {
        PrivateDuaVaultDialog(onDismiss = { showPrivateDuaVault = false })
    }

    if (showFastingDuaDialog) {
        AlertDialog(
            onDismissRequest = { showFastingDuaDialog = false },
            title = { Text(L10n.pick(lang, "أدعية الصيام والإفطار", "Fasting & Iftar Duas")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = L10n.pick(lang, "عند الإفطار:", "Upon Breaking Fast:"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = noorColors.goldAccent
                    )
                    Text(
                        text = "ذَهَبَ الظَّمَأُ، وَابْتَلَّتِ الْعُرُوقُ، وَثَبَتَ الْأَجْرُ إِنْ شَاءَ اللَّهُ.",
                        fontFamily = AmiriQuranFontFamily,
                        fontSize = 22.sp,
                        lineHeight = 36.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = L10n.pick(lang, "تذكير بصيام الأيام البيض:", "White Days Note:"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldPrimary
                    )
                    Text(
                        text = L10n.pick(
                            lang,
                            "النيّة محلّها القلب قبل الفجر لصيام النفل أو الفرض، ومن السنة السحور ولو بجرعة ماء.",
                            "Intention is in the heart, and Suhoor carries great blessing even with a sip of water."
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showFastingDuaDialog = false
                        onOpenSunnahFast()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text(L10n.pick(lang, "فتح مخطط الأيام البيض", "Open White Days"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showFastingDuaDialog = false }) {
                    Text(L10n.pick(lang, "إغلاق", "Close"))
                }
            }
        )
    }
}

private fun categoryIcon(category: AdhkarCategory): ImageVector = when (category) {
    AdhkarCategory.MORNING -> Icons.Rounded.WbSunny
    AdhkarCategory.EVENING -> Icons.Rounded.NightsStay
    AdhkarCategory.AFTER_PRAYER -> Icons.Rounded.Mosque
    AdhkarCategory.SLEEP -> Icons.Rounded.Bedtime
    AdhkarCategory.WAKING -> Icons.Rounded.WbTwilight
    AdhkarCategory.WUDU -> Icons.Rounded.WaterDrop
    AdhkarCategory.MOSQUE -> Icons.Rounded.Mosque
    AdhkarCategory.HOME -> Icons.Rounded.Home
    AdhkarCategory.FOOD_DRINK -> Icons.Rounded.Restaurant
    AdhkarCategory.TRAVEL -> Icons.Rounded.FlightTakeoff
    AdhkarCategory.RIDING -> Icons.Rounded.DirectionsCar
    AdhkarCategory.ANXIETY -> Icons.Rounded.Healing
    AdhkarCategory.ISTIGHFAR -> Icons.Rounded.SelfImprovement
    AdhkarCategory.TASBEEH_DHIKR -> Icons.Rounded.TouchApp
    AdhkarCategory.QURANIC_DUA -> Icons.Rounded.MenuBook
    AdhkarCategory.PROPHETIC_DUA -> Icons.Rounded.AutoAwesome
    AdhkarCategory.FRIDAY -> Icons.Rounded.LightMode
    AdhkarCategory.HAJJ_UMRAH -> Icons.Rounded.Public
    AdhkarCategory.RAIN_WEATHER -> Icons.Rounded.Air
    AdhkarCategory.VISITING_SICK -> Icons.Rounded.LocalHospital
    AdhkarCategory.CONDOLENCE -> Icons.Rounded.VolunteerActivism
    AdhkarCategory.BATHROOM -> Icons.Rounded.Wc
    AdhkarCategory.ADHAN -> Icons.Rounded.Campaign
    AdhkarCategory.GENERAL_SUPPLICATIONS -> Icons.Rounded.Spa
}
