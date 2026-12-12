package com.example.ui.components

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.security.NoorCryptoVault
import com.example.security.NoorEncryptedPrefs
import com.example.security.PrivateDuaEntry
import com.example.security.PrivateDuaVault
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.LocalNoorVisualSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Hardware AES-256-GCM + RFC-5869 HKDF HMAC-SHA256 verified store tracking
 * fulfilled personal wishes & answered duas without modifying PrivateDuaVault records.
 */
object PrivateWishFulfilledStore {
    private const val PREF_FILE = "noor_private_wishes_fulfilled"
    private const val KEY_IDS = "fulfilled_ids_json"
    private const val KEY_SEAL = "fulfilled_ids_hkdf_seal"
    private const val HMAC_DOMAIN = "private_wish_fulfilled_v1"

    fun loadFulfilledIds(context: Context): Set<String> {
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        val raw = prefs.getString(KEY_IDS, "").orEmpty()
        if (raw.isBlank()) return emptySet()
        val seal = prefs.getString(KEY_SEAL, "").orEmpty()
        val ok = seal.isNotBlank() && NoorCryptoVault.verifyDomainHmac(
            domain = HMAC_DOMAIN,
            data = raw,
            expectedHex = seal
        )
        if (!ok) return emptySet()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptySet()
        return buildSet {
            for (i in 0 until arr.length()) {
                val id = arr.optString(i)
                if (id.isNotBlank()) add(id)
            }
        }
    }

    fun toggleFulfilled(context: Context, entryId: String): Set<String> {
        val next = loadFulfilledIds(context).toMutableSet()
        if (!next.add(entryId)) {
            next.remove(entryId)
        }
        persist(context, next)
        return next
    }

    fun removeIfPresent(context: Context, entryId: String): Set<String> {
        val current = loadFulfilledIds(context)
        if (!current.contains(entryId)) return current
        val next = current - entryId
        persist(context, next)
        return next
    }

    fun clearAll(context: Context) {
        NoorEncryptedPrefs.open(context, PREF_FILE).clear()
    }

    private fun persist(context: Context, ids: Set<String>) {
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        val raw = JSONArray(ids.sorted()).toString()
        val seal = NoorCryptoVault.computeDomainHmac(domain = HMAC_DOMAIN, data = raw)
        prefs.putString(KEY_IDS, raw)
        prefs.putString(KEY_SEAL, seal)
    }
}

/**
 * Collapsible Home Card for writing & pinning personal encrypted Wishes and Private Duas
 * ("دفتر الأماني والأدعية المشفّر"), backed by Android Keystore AES-256-GCM + HKDF HMAC-SHA256.
 */
@Composable
fun PrivateWishesAndDuaHomeCard(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    val visualSettings = LocalNoorVisualSettings.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var expanded by rememberSaveable { mutableStateOf(false) }
    var showFullVaultDialog by remember { mutableStateOf(false) }
    var entries by remember { mutableStateOf<List<PrivateDuaEntry>>(emptyList()) }
    var fulfilledIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var wishInput by remember { mutableStateOf("") }

    val quickTags = remember(lang) {
        listOf(
            L10n.pick(lang, "أمنية خاصة", "Wish"),
            L10n.pick(lang, "للوالدين", "Parents"),
            L10n.pick(lang, "رزق وبركة", "Rizq"),
            L10n.pick(lang, "شفاء وعافية", "Healing"),
            L10n.pick(lang, "توفيق وهداية", "Guidance")
        )
    }
    var selectedTag by remember(quickTags) { mutableStateOf(quickTags.first()) }

    fun reloadAsync() {
        scope.launch {
            val (loadedEntries, loadedFulfilled) = withContext(Dispatchers.IO) {
                PrivateDuaVault.loadAll(context) to PrivateWishFulfilledStore.loadFulfilledIds(context)
            }
            entries = loadedEntries
            fulfilledIds = loadedFulfilled
        }
    }

    LaunchedEffect(Unit) {
        reloadAsync()
    }

    val burstAnim = remember { Animatable(0f) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "wishes_card_arrow"
    )
    val verifiedCount = entries.count { it.integrityVerified }
    val fulfilledCount = entries.count { fulfilledIds.contains(it.id) }

    LiquidGlassCard(
        goldBorder = expanded || fulfilledCount > 0,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier
            .noor3dCardEntrance(delayMillis = 90)
            .testTag("home_private_wishes_card")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (visualSettings.effectsCelebrationsEnabled && burstAnim.value > 0f && burstAnim.value < 1f) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val t = burstAnim.value
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.40f
                    val maxR = size.minDimension * 0.45f
                    for (i in 0 until 14) {
                        val angle = (i * (360.0 / 14.0)) * PI / 180.0
                        val r = maxR * (0.22f + t * 0.78f)
                        val px = cx + (r * cos(angle)).toFloat()
                        val py = cy + (r * sin(angle)).toFloat()
                        drawCircle(
                            color = (if (i % 2 == 0) GoldBright else EmeraldBright).copy(alpha = (1f - t) * 0.80f),
                            radius = (2.6f + (1f - t) * 2.4f).dp.toPx(),
                            center = Offset(px, py)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expanded = !expanded },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Noor3DFeatureIconTile(
                            icon = Icons.Rounded.Lock,
                            contentDescription = null,
                            accentHint = GoldBright,
                            size = 38.dp,
                            cornerRadius = 12.dp,
                            iconSize = 20.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = L10n.pick(
                                        lang,
                                        "خزنة الأماني والأدعية المشفّرة ✨",
                                        "Encrypted Wishes & Private Duas ✨"
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = noorColors.goldAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = L10n.pick(lang, "تشفير عتادي AES-256", "AES-256 Hardware Encrypted"),
                                    tint = noorColors.emeraldAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = L10n.pick(
                                    lang,
                                    if (entries.isEmpty()) "اكتب أمنياتك ودعاءك بسرّية وتشفير AES-256"
                                    else "محفوظ: $verifiedCount · تحقّق بفضل الله: $fulfilledCount",
                                    if (entries.isEmpty()) "Write wishes & personal duas sealed with AES-256"
                                    else "Saved: $verifiedCount · Answered: $fulfilledCount"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = { showFullVaultDialog = true },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(GoldPrimary.copy(alpha = 0.14f))
                            .border(1.dp, GoldPrimary.copy(alpha = 0.36f), CircleShape)
                            .testTag("home_wishes_open_full_dialog_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = L10n.pick(lang, "فتح الخزنة الكاملة", "Open Full Vault"),
                            tint = noorColors.goldAccent,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(EmeraldPrimary.copy(alpha = 0.14f))
                            .border(1.dp, GoldPrimary.copy(alpha = 0.38f), CircleShape)
                            .testTag("home_wishes_expand_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = L10n.pick(lang, "توسيع أو طي الأماني", "Expand or collapse wishes"),
                            tint = noorColors.goldAccent,
                            modifier = Modifier.rotate(arrowRotation)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = expanded,
                    enter = expandVertically(
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                    ) + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier.padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(quickTags) { tag ->
                                val isSelected = selectedTag == tag
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (isSelected) GoldPrimary.copy(alpha = 0.22f)
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                                        )
                                        .border(
                                            1.dp,
                                            if (isSelected) GoldBright else noorColors.glassBorderBottom,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { selectedTag = tag }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) noorColors.goldAccent else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = wishInput,
                            onValueChange = { wishInput = it },
                            minLines = 2,
                            maxLines = 4,
                            label = {
                                Text(
                                    L10n.pick(
                                        lang,
                                        "اكتب أمنيتك أو دعاءك الخاص هنا...",
                                        "Write your wish or private dua here..."
                                    )
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_wish_text_input")
                        )

                        Button(
                            onClick = {
                                val text = wishInput.trim()
                                if (text.isNotEmpty()) {
                                    scope.launch {
                                        val added = withContext(Dispatchers.IO) {
                                            PrivateDuaVault.addDua(
                                                context = context,
                                                title = selectedTag,
                                                text = text,
                                                categoryTag = selectedTag
                                            )
                                        }
                                        if (added != null) {
                                            wishInput = ""
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            reloadAsync()
                                        }
                                    }
                                }
                            },
                            enabled = wishInput.trim().isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_wish_save_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(L10n.pick(lang, "حفظ في الخزنة المشفّرة", "Save Encrypted Wish / Dua"))
                        }

                        if (entries.isEmpty()) {
                            Text(
                                text = L10n.pick(
                                    lang,
                                    "كل ما تكتبه هنا يُشفّر محلياً بمفتاح جهازك (AES-256-GCM) مع ختم التحقق من العبث ولا يُرفع لأي خادم.",
                                    "Everything written here is AES-256-GCM encrypted & HKDF sealed locally on your device."
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            entries.take(5).forEach { entry ->
                                val isAnswered = fulfilledIds.contains(entry.id)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (isAnswered) EmeraldPrimary.copy(alpha = 0.16f)
                                            else noorColors.glassSurface.copy(alpha = 0.56f)
                                        )
                                        .border(
                                            1.dp,
                                            when {
                                                !entry.integrityVerified -> Color(0xFFEF4444)
                                                isAnswered -> GoldBright.copy(alpha = 0.65f)
                                                else -> noorColors.glassBorderBottom
                                            },
                                            RoundedCornerShape(14.dp)
                                        )
                                        .padding(10.dp)
                                        .testTag("home_wish_item_${entry.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = if (isAnswered) Icons.Rounded.AutoAwesome else Icons.Rounded.VerifiedUser,
                                                contentDescription = null,
                                                tint = if (isAnswered) GoldBright else noorColors.emeraldAccent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = entry.categoryTag,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = noorColors.goldAccent,
                                                maxLines = 1
                                            )
                                            if (isAnswered) {
                                                Text(
                                                    text = L10n.pick(lang, "· تحقّقت الحمد لله", "· Answered"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = noorColors.emeraldAccent,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = {
                                                    scope.launch {
                                                        val updated = withContext(Dispatchers.IO) {
                                                            PrivateWishFulfilledStore.toggleFulfilled(context, entry.id)
                                                        }
                                                        val nowAnswered = updated.contains(entry.id)
                                                        fulfilledIds = updated
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        if (nowAnswered && visualSettings.effectsCelebrationsEnabled) {
                                                            burstAnim.snapTo(0f)
                                                            burstAnim.animateTo(
                                                                1f,
                                                                animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing)
                                                            )
                                                        }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .testTag("home_wish_answered_btn_${entry.id}")
                                            ) {
                                                Icon(
                                                    imageVector = if (isAnswered) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                    contentDescription = L10n.pick(lang, "تحديد كأمنية متحققة", "Mark answered"),
                                                    tint = if (isAnswered) GoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    scope.launch {
                                                        entries = withContext(Dispatchers.IO) {
                                                            PrivateDuaVault.toggleFavorite(context, entry.id)
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (entry.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                    contentDescription = L10n.pick(lang, "تثبيت", "Favorite"),
                                                    tint = if (entry.isFavorite) noorColors.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    scope.launch {
                                                        val (nextEntries, nextFulfilled) = withContext(Dispatchers.IO) {
                                                            val afterDel = PrivateDuaVault.deleteDua(context, entry.id)
                                                            val afterFul = PrivateWishFulfilledStore.removeIfPresent(context, entry.id)
                                                            afterDel to afterFul
                                                        }
                                                        entries = nextEntries
                                                        fulfilledIds = nextFulfilled
                                                    }
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = L10n.pick(lang, "حذف", "Delete"),
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = entry.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textDecoration = if (isAnswered) TextDecoration.None else TextDecoration.None
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFullVaultDialog) {
        PrivateDuaVaultDialog(
            onDismiss = {
                showFullVaultDialog = false
                reloadAsync()
            }
        )
    }
}
