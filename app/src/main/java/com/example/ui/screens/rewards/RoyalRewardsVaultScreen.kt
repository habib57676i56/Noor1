package com.example.ui.screens.rewards

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.analytics.AppOpenChronicleTracker
import com.example.domain.certificates.CertificateCategory
import com.example.domain.certificates.NoorCertificateRenderer
import com.example.domain.certificates.NoorCertificateSpec
import com.example.domain.rewards.MissionProgressSnapshot
import com.example.domain.rewards.RewardGiftType
import com.example.domain.rewards.RoyalRewardsVaultEngine
import com.example.domain.rewards.RoyalVaultThemePreset
import com.example.ui.components.Icon
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.viewmodel.NoorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun RoyalRewardsVaultScreen(
    viewModel: NoorViewModel,
    onBack: () -> Unit,
    onNavigateMissionAction: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()

    val stats by viewModel.statsSummary.collectAsStateWithLifecycle()
    val userProfile by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val vault by RoyalRewardsVaultEngine.state.collectAsStateWithLifecycle()
    val chronicle by AppOpenChronicleTracker.snapshot.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        RoyalRewardsVaultEngine.ensureLoaded(context)
        AppOpenChronicleTracker.ensureLoaded(context)
    }

    val activeTheme = vault.activeTheme
    val dawnOpens = remember(chronicle) { (3..5).sumOf { if (it in chronicle.hourCounts.indices) chronicle.hourCounts[it] else 0 } }
    val allMissions = remember(stats, dawnOpens, chronicle.totalLifetimeOpens, vault) {
        RoyalRewardsVaultEngine.evaluateMissions(
            stats = stats,
            dawnOpensCount = dawnOpens,
            totalOpensCount = chronicle.totalLifetimeOpens.toInt(),
            vault = vault
        )
    }

    var filterIdx by remember { mutableIntStateOf(0) } // 0=All, 1=Ready, 2=In Progress, 3=Claimed
    var unboxingMission by remember { mutableStateOf<MissionProgressSnapshot?>(null) }
    var honoreeDraft by remember(vault.sadaqahHonoreeName) { mutableStateOf(vault.sadaqahHonoreeName) }

    val readyCount = allMissions.count { it.isReadyToOpen }
    val claimedCount = allMissions.count { it.isClaimed }
    val recipientName = remember(userProfile, currentUser, lang) {
        userProfile?.displayName?.takeIf { it.isNotBlank() }
            ?: currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: L10n.pick(lang, "قارئ نور الكريم", "Noble NOOR Member")
    }

    val filteredMissions = remember(allMissions, filterIdx) {
        when (filterIdx) {
            1 -> allMissions.filter { it.isReadyToOpen }
            2 -> allMissions.filter { !it.isUnlocked && !it.isClaimed }
            3 -> allMissions.filter { it.isClaimed }
            else -> allMissions
        }
    }

    fun exportCertificate(
        titleAr: String,
        titleEn: String,
        detailAr: String,
        detailEn: String,
        serial: String,
        category: CertificateCategory,
        customName: String = recipientName
    ) {
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                val spec = NoorCertificateSpec(
                    recipientName = customName,
                    category = category,
                    achievementTitle = L10n.pick(lang, titleAr, titleEn),
                    detailLine = L10n.pick(lang, detailAr, detailEn),
                    scoreBadge = L10n.pick(lang, "وسام ملكي مُعتمد", "VERIFIED ROYAL HONOR"),
                    rankLabel = L10n.pick(lang, vault.equippedBadgeAr.ifBlank { "عضو نور المميّز" }, vault.equippedBadgeEn.ifBlank { "NOOR Honored Member" }),
                    city = L10n.pick(lang, userProfile?.cityNameAr.orEmpty(), userProfile?.cityName.orEmpty()),
                    dateText = NoorCertificateRenderer.formatTodayDate(lang),
                    serialCode = serial,
                    theme = activeTheme.certTheme,
                    isArabic = lang.isRtl
                )
                val bmp = NoorCertificateRenderer.renderCertificateBitmap(context, spec)
                try {
                    NoorCertificateRenderer.shareImageBitmap(
                        context = context,
                        bitmap = bmp,
                        filePrefix = "noor_royal_reward",
                        caption = L10n.pick(lang, "$titleAr — عبر تطبيق نور", "$titleEn — via NOOR App")
                    )
                } finally {
                    if (!bmp.isRecycled) bmp.recycle()
                }
            }
            if (res.isFailure) {
                Toast.makeText(
                    context,
                    L10n.pick(lang, "تعذر إنشاء الشهادة الآن", "Could not generate certificate"),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(activeTheme.bgTop, activeTheme.bgMid, activeTheme.bgBottom))
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("royal_rewards_vault_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("royal_vault_back_button")) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = L10n.pick(lang, "رجوع", "Back"),
                                tint = Color.White
                            )
                        }
                        Column {
                            Text(
                                text = L10n.pick(lang, "خزانة هدايا نور الملكية", "NOOR Royal Rewards Vault"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = L10n.pick(lang, "ثيمات نادرة، أوسمة فاخرة، شهادات وأثر جاري", "Rare themes, badges, certificates & Sadaqah cards"),
                                style = MaterialTheme.typography.labelSmall,
                                color = activeTheme.accent.copy(alpha = 0.88f)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(activeTheme.accent.copy(alpha = 0.16f))
                            .border(1.dp, activeTheme.accent.copy(alpha = 0.55f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = activeTheme.accent, modifier = Modifier.size(22.dp))
                    }
                }
            }

            // Hero Summary Card
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(activeTheme.cardTint, activeTheme.bgMid)
                            )
                        )
                        .border(1.dp, activeTheme.accent.copy(alpha = 0.52f), RoundedCornerShape(22.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = recipientName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            val activeBadge = L10n.pick(
                                lang,
                                vault.equippedBadgeAr.ifBlank { "لا يوجد وسام مُجهّز بعد" },
                                vault.equippedBadgeEn.ifBlank { "No honor badge equipped yet" }
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Verified, contentDescription = null, tint = activeTheme.accent, modifier = Modifier.size(15.dp))
                                Text(
                                    text = activeBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = activeTheme.accent
                                )
                            }
                        }
                        if (readyCount > 0) {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(activeTheme.accent)
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = Color(0xFF071A14), modifier = Modifier.size(15.dp))
                                Text(
                                    text = L10n.pick(lang, "$readyCount جاهزة!", "$readyCount Ready!"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF071A14)
                                )
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VaultStatMini(L10n.pick(lang, "مفتوحة", "Claimed"), "$claimedCount/${allMissions.size}", activeTheme.accent, Modifier.weight(1f))
                        VaultStatMini(L10n.pick(lang, "جاهزة للفتح", "Ready"), "$readyCount", Color(0xFF2DD4A0), Modifier.weight(1f))
                        VaultStatMini(L10n.pick(lang, "فتحات الفجر", "Dawn Opens"), "$dawnOpens", Color(0xFF7DD3FC), Modifier.weight(1f))
                    }

                    // Unlocked Themes Switcher
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = activeTheme.accent, modifier = Modifier.size(16.dp))
                        Text(
                            text = L10n.pick(lang, "مظهر الخزانة الملكي:", "Vault Theme:"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(RoyalVaultThemePreset.entries) { preset ->
                            val unlocked = preset == RoyalVaultThemePreset.EMERALD_CLASSIC ||
                                allMissions.any { it.mission.unlockThemeKey == preset.key && it.isClaimed }
                            val selected = vault.equippedThemeKey == preset.key
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) preset.accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f))
                                    .border(
                                        width = if (selected) 1.4.dp else 0.7.dp,
                                        color = if (selected) preset.accent else Color.White.copy(alpha = if (unlocked) 0.24f else 0.09f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable(enabled = unlocked) {
                                        RoyalRewardsVaultEngine.equipTheme(context, preset.key)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(if (unlocked) preset.accent else Color.Gray))
                                Text(
                                    text = if (unlocked) L10n.pick(lang, preset.titleAr, preset.titleEn)
                                    else "🔒 ${L10n.pick(lang, preset.titleAr, preset.titleEn)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (unlocked) Color.White else Color.White.copy(alpha = 0.45f),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Filter Pills
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val tabs = listOf(
                        0 to L10n.pick(lang, "الكل (${allMissions.size})", "All (${allMissions.size})"),
                        1 to L10n.pick(lang, "جاهزة ($readyCount)", "Ready ($readyCount)"),
                        2 to L10n.pick(lang, "جارية", "Active"),
                        3 to L10n.pick(lang, "خزانتي ($claimedCount)", "Claimed ($claimedCount)")
                    )
                    items(tabs) { (idx, label) ->
                        val selected = filterIdx == idx
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .background(if (selected) activeTheme.accent else Color.White.copy(alpha = 0.08f))
                                .border(0.8.dp, if (selected) activeTheme.accent else Color.White.copy(alpha = 0.16f), CircleShape)
                                .clickable { filterIdx = idx }
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color(0xFF071A14) else Color.White
                            )
                        }
                    }
                }
            }

            // Sadaqah Jariyah Dedication Card Builder (when unlocked!)
            val sadaqahMission = allMissions.firstOrNull { it.mission.giftType == RewardGiftType.SADAQAH_CARD }
            if (sadaqahMission != null && sadaqahMission.isClaimed) {
                item(key = "sadaqah_builder") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF0A2A22))
                            .border(1.2.dp, Color(0xFF2DD4A0).copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = Color(0xFF2DD4A0), modifier = Modifier.size(20.dp))
                            Text(
                                text = L10n.pick(lang, "بطاقة إهداء الأجر الجاري", "Ongoing Sadaqah Dedication Card"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                        OutlinedTextField(
                            value = honoreeDraft,
                            onValueChange = { honoreeDraft = it.take(60) },
                            label = { Text(L10n.pick(lang, "اسم مَن تُهدي له الأجر والدعاء (مثلاً: والدتي)", "Honoree Name (e.g. My Mother)")) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF2DD4A0),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                val target = honoreeDraft.trim().ifBlank { recipientName }
                                RoyalRewardsVaultEngine.saveHonoreeName(context, target)
                                exportCertificate(
                                    titleAr = "بطاقة إهداء أجر ودعاء صادق",
                                    titleEn = "Sadaqah Jariyah Spiritual Dedication",
                                    detailAr = "اللهم اجعل هذا الذكر والقرآن نوراً ورحمةً وصدقة جارية عن $target",
                                    detailEn = "May Allah make this remembrance a lasting charity and light for $target",
                                    serial = sadaqahMission.claimRecord?.serialCode ?: RoyalRewardsVaultEngine.generateGiftSerial("sadaqah_$target"),
                                    category = CertificateCategory.ADHKAR_STREAK,
                                    customName = target
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2DD4A0), contentColor = Color(0xFF041A13)),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.IosShare, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = L10n.pick(lang, "إصدار ومشاركة بطاقة الأجر", "Generate & Share Dedication Card"),
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            // Mission Cards List
            if (filteredMissions.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = activeTheme.accent, modifier = Modifier.size(28.dp))
                        Text(
                            text = L10n.pick(lang, "لا توجد هدايا في هذا التصنيف حالياً.", "No rewards in this filter right now."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            } else {
                items(filteredMissions, key = { it.mission.id }) { snap ->
                    val m = snap.mission
                    val rarityColor = Color(m.rarity.accentHex)
                    val isBadgeEquipped = m.unlockBadgeAr.isNotBlank() && vault.equippedBadgeAr == m.unlockBadgeAr
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        if (snap.isReadyToOpen) rarityColor.copy(alpha = 0.16f) else activeTheme.cardTint,
                                        activeTheme.bgMid
                                    )
                                )
                            )
                            .border(
                                width = if (snap.isReadyToOpen || m.isAdminDrop) 1.4.dp else 0.8.dp,
                                color = if (snap.isReadyToOpen) rarityColor else rarityColor.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(20.dp)
                            )
                            .padding(16.dp)
                            .testTag("royal_mission_card_${m.id}"),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (m.isAdminDrop) "✨ ${L10n.pick(lang, m.titleAr, m.titleEn)}" else L10n.pick(lang, m.titleAr, m.titleEn),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    text = L10n.pick(lang, m.subtitleAr, m.subtitleEn),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(rarityColor.copy(alpha = 0.16f))
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = L10n.pick(lang, m.rarity.labelAr, m.rarity.labelEn),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = rarityColor
                                )
                            }
                        }

                        // Reward preview line
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = rarityColor, modifier = Modifier.size(16.dp))
                            Text(
                                text = L10n.pick(lang, "الهدية: ${m.rewardTitleAr}", "Gift: ${m.rewardTitleEn}"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = rarityColor
                            )
                        }

                        // Real Progress Bar
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    text = L10n.pick(lang, m.metricKey.labelAr, m.metricKey.labelEn),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.65f)
                                )
                                Text(
                                    text = "${snap.currentValue.coerceAtMost(m.targetValue)} / ${m.targetValue}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    fontWeight = FontWeight.Bold,
                                    color = if (snap.isUnlocked) Color(0xFF2DD4A0) else Color.White
                                )
                            }
                            LinearProgressIndicator(
                                progress = { snap.progressFraction },
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                                color = if (snap.isUnlocked) Color(0xFF2DD4A0) else rarityColor,
                                trackColor = Color.White.copy(alpha = 0.12f)
                            )
                        }

                        // Action Buttons
                        when {
                            snap.isReadyToOpen -> {
                                Button(
                                    onClick = { unboxingMission = snap },
                                    colors = ButtonDefaults.buttonColors(containerColor = rarityColor, contentColor = Color(0xFF071A14)),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("open_reward_${m.id}")
                                ) {
                                    Icon(Icons.Rounded.CardGiftcard, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = L10n.pick(lang, "افتح الهدية الملكية الآن ✨", "Open Royal Gift Now ✨"),
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            snap.isClaimed -> {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (m.unlockBadgeAr.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                RoyalRewardsVaultEngine.equipBadge(context, m.unlockBadgeAr, m.unlockBadgeEn)
                                            },
                                            border = BorderStroke(1.dp, if (isBadgeEquipped) Color(0xFF2DD4A0) else rarityColor.copy(alpha = 0.55f)),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) {
                                            Icon(
                                                if (isBadgeEquipped) Icons.Rounded.CheckCircle else Icons.Rounded.Verified,
                                                contentDescription = null,
                                                tint = if (isBadgeEquipped) Color(0xFF2DD4A0) else rarityColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = if (isBadgeEquipped) L10n.pick(lang, "الوسام مُجهّز", "Equipped") else L10n.pick(lang, "تجهيز الوسام", "Equip Badge"),
                                                color = if (isBadgeEquipped) Color(0xFF2DD4A0) else rarityColor,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            exportCertificate(
                                                titleAr = m.rewardTitleAr,
                                                titleEn = m.rewardTitleEn,
                                                detailAr = m.founderNoteAr,
                                                detailEn = m.founderNoteEn,
                                                serial = snap.claimRecord?.serialCode ?: RoyalRewardsVaultEngine.generateGiftSerial(m.id),
                                                category = m.certCategory
                                            )
                                        },
                                        border = BorderStroke(1.dp, rarityColor.copy(alpha = 0.55f)),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.IosShare, contentDescription = null, tint = rarityColor, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(L10n.pick(lang, "شهادة", "Certificate"), color = rarityColor, maxLines = 1)
                                    }
                                }
                            }
                            else -> {
                                OutlinedButton(
                                    onClick = { onNavigateMissionAction(m.actionRouteKey) },
                                    border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = L10n.pick(lang, "انتقل لإكمال المهمة", "Go Complete Mission"),
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Cinematic 3D Gift Unboxing Dialog
    unboxingMission?.let { snap ->
        RoyalGiftUnboxingDialog(
            mission = snap.mission,
            onClaimConfirmed = { RoyalRewardsVaultEngine.claimMissionReward(context, snap.mission) },
            onEquipAndClose = {
                if (snap.mission.unlockThemeKey.isNotBlank()) {
                    RoyalRewardsVaultEngine.equipTheme(context, snap.mission.unlockThemeKey)
                }
                if (snap.mission.unlockBadgeAr.isNotBlank()) {
                    RoyalRewardsVaultEngine.equipBadge(context, snap.mission.unlockBadgeAr, snap.mission.unlockBadgeEn)
                }
                unboxingMission = null
            },
            onShareCertificate = { rec ->
                exportCertificate(
                    titleAr = snap.mission.rewardTitleAr,
                    titleEn = snap.mission.rewardTitleEn,
                    detailAr = snap.mission.founderNoteAr,
                    detailEn = snap.mission.founderNoteEn,
                    serial = rec.serialCode,
                    category = snap.mission.certCategory
                )
            },
            onDismiss = { unboxingMission = null }
        )
    }
}

@Composable
private fun VaultStatMini(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.12f))
            .border(0.7.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace),
            fontWeight = FontWeight.ExtraBold,
            color = accent,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = Color.White.copy(alpha = 0.72f),
            maxLines = 1
        )
    }
}
