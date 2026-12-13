package com.example.ui.components

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.security.NoorCryptoVault
import com.example.security.NoorEncryptedPrefs
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.SemanticSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class SadaqahPledgeRecord(
    val id: String,
    val title: String,
    val category: String,
    val timestampMs: Long
)

data class NoorSupporterState(
    val supporterBadgeEnabled: Boolean = false,
    val pledges: List<SadaqahPledgeRecord> = emptyList()
)

/**
 * Hardware AES-256-GCM + RFC-5869 HKDF HMAC-SHA256 verified store for NOOR's
 * voluntary Free Supporter & Sadaqah Jariyah pledge tracker (100% free, zero paywalls).
 */
object NoorSupporterStore {
    private const val PREF_FILE = "noor_supporter_sadaqah"
    private const val KEY_STATE = "supporter_state_json"
    private const val KEY_SEAL = "supporter_state_hkdf_seal"
    private const val HMAC_DOMAIN = "supporter_sadaqah_v1"

    fun load(context: Context): NoorSupporterState {
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        val raw = prefs.getString(KEY_STATE, "").orEmpty()
        if (raw.isBlank()) return NoorSupporterState()
        val seal = prefs.getString(KEY_SEAL, "").orEmpty()
        val ok = seal.isNotBlank() && NoorCryptoVault.verifyDomainHmac(
            domain = HMAC_DOMAIN,
            data = raw,
            expectedHex = seal
        )
        if (!ok) return NoorSupporterState()
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return NoorSupporterState()
        val badge = root.optBoolean("badgeEnabled", false)
        val arr = root.optJSONArray("pledges") ?: JSONArray()
        val pledges = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                val title = obj.optString("title")
                if (id.isNotBlank() && title.isNotBlank()) {
                    add(
                        SadaqahPledgeRecord(
                            id = id,
                            title = title,
                            category = obj.optString("category", "CUSTOM"),
                            timestampMs = obj.optLong("timestampMs", 0L)
                        )
                    )
                }
            }
        }
        return NoorSupporterState(supporterBadgeEnabled = badge, pledges = pledges)
    }

    fun setBadgeEnabled(context: Context, enabled: Boolean): NoorSupporterState {
        val current = load(context)
        val next = current.copy(supporterBadgeEnabled = enabled)
        persist(context, next)
        return next
    }

    fun addPledge(context: Context, title: String, category: String = "CUSTOM"): NoorSupporterState {
        val clean = title.trim().take(120)
        if (clean.isEmpty()) return load(context)
        val current = load(context)
        val entry = SadaqahPledgeRecord(
            id = UUID.randomUUID().toString(),
            title = clean,
            category = category,
            timestampMs = System.currentTimeMillis()
        )
        val next = current.copy(pledges = (listOf(entry) + current.pledges).take(40))
        persist(context, next)
        return next
    }

    fun removePledge(context: Context, id: String): NoorSupporterState {
        val current = load(context)
        val next = current.copy(pledges = current.pledges.filterNot { it.id == id })
        persist(context, next)
        return next
    }

    fun clearAll(context: Context) {
        NoorEncryptedPrefs.open(context, PREF_FILE).clear()
    }

    private fun persist(context: Context, state: NoorSupporterState) {
        val arr = JSONArray()
        state.pledges.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("title", p.title)
                    put("category", p.category)
                    put("timestampMs", p.timestampMs)
                }
            )
        }
        val root = JSONObject().apply {
            put("badgeEnabled", state.supporterBadgeEnabled)
            put("pledges", arr)
        }.toString()
        val seal = NoorCryptoVault.computeDomainHmac(domain = HMAC_DOMAIN, data = root)
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        prefs.putString(KEY_STATE, root)
        prefs.putString(KEY_SEAL, seal)
    }
}

@Composable
fun SupporterSadaqahCard(
    onOpenShareInvite: () -> Unit,
    onOpenSupport: () -> Unit,
    onBadgeChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var expanded by rememberSaveable { mutableStateOf(false) }
    var state by remember { mutableStateOf(NoorSupporterState()) }
    var loaded by remember { mutableStateOf(false) }
    var customDeedInput by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val loadedState = withContext(Dispatchers.IO) { NoorSupporterStore.load(context) }
        state = loadedState
        loaded = true
        onBadgeChanged(loadedState.supporterBadgeEnabled)
    }

    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "supporter_arrow_rotation"
    )

    LiquidGlassCard(
        strong = true,
        goldBorder = true,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier
            .noor3dCardEntrance(delayMillis = 90)
            .testTag("home_supporter_sadaqah_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clickable { expanded = !expanded }
            ) {
                Noor3DFeatureIconTile(
                    icon = Icons.Rounded.VolunteerActivism,
                    contentDescription = null,
                    size = 38.dp,
                    cornerRadius = 12.dp,
                    iconSize = 20.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = L10n.pick(lang, "داعم نور والصدقة الجارية", "NOOR Supporter & Sadaqah Jariyah"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = noorColors.goldAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = L10n.pick(
                            lang,
                            "نور مجاني ١٠٠٪ · أعمالي للصدقة الجارية: ${state.pledges.size}",
                            "100% Free Forever · Logged Deeds: ${state.pledges.size}"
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
                onClick = { expanded = !expanded },
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(GoldPrimary.copy(alpha = 0.16f))
                    .border(1.dp, GoldPrimary.copy(alpha = 0.42f), CircleShape)
                    .testTag("home_supporter_expand_toggle")
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = L10n.pick(lang, "توسيع أو طيّ بطاقة الداعم", "Expand or collapse Supporter Hub"),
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
            Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(EmeraldPrimary.copy(alpha = 0.14f))
                        .border(1.dp, GoldPrimary.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = L10n.pick(
                            lang,
                            "تطبيق نور مجاني ١٠٠٪ بدون أي اشتراك إجباري أو قفل للمميزات، ليبقى صدقة جارية نافعة للجميع بإذن الله.",
                            "NOOR is 100% free with zero paywalls or locked features — built to remain ongoing Sadaqah Jariyah for the Ummah."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Voluntary Honorary Profile Badge toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = noorColors.goldAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = L10n.pick(lang, "تفعيل وسام «داعم الصدقة الجارية»", "Enable \"Sadaqah Supporter\" Badge"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = L10n.pick(lang, "يظهر بجانب اسمك في الرئيسية تشجيعاً للخير", "Appears gently beside your name on Home"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = state.supporterBadgeEnabled,
                        enabled = loaded,
                        onCheckedChange = { enabled ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                val next = withContext(Dispatchers.IO) {
                                    NoorSupporterStore.setBadgeEnabled(context, enabled)
                                }
                                state = next
                                onBadgeChanged(next.supporterBadgeEnabled)
                            }
                        },
                        modifier = Modifier.testTag("supporter_badge_switch")
                    )
                }

                // Quick 1-Tap Sadaqah Jariyah Actions
                Text(
                    text = L10n.pick(lang, "أضف نية أو عملاً للصدقة الجارية:", "Log an ongoing Sadaqah Jariyah deed:"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = noorColors.goldAccent
                )
                val quickPresets = remember(lang) {
                    listOf(
                        "SHARE_APP" to L10n.pick(lang, "دعوة شخص لتحميل نور", "Share NOOR with someone"),
                        "MUSHAF_WAQF" to L10n.pick(lang, "وقف أو إهداء مصحف", "Gift/Waqf a Mushaf"),
                        "DUA_UMMAH" to L10n.pick(lang, "دعاء للمسلمين والقائمين على نور", "Dua for Ummah & creators")
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickPresets.size) { index ->
                        val (cat, label) = quickPresets[index]
                        LiquidGlassChip(
                            label = "+ $label",
                            selected = false,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                scope.launch {
                                    val next = withContext(Dispatchers.IO) {
                                        NoorSupporterStore.addPledge(context, label, cat)
                                    }
                                    state = next
                                }
                            },
                            modifier = Modifier.testTag("supporter_quick_deed_$index")
                        )
                    }
                }

                // Custom Sadaqah Jariyah Intention Input
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customDeedInput,
                        onValueChange = { customDeedInput = it },
                        singleLine = true,
                        label = { Text(L10n.pick(lang, "اكتب صدقة جارية أو عملاً صالحاً", "Write a Sadaqah deed or intention")) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("supporter_custom_deed_input")
                    )
                    Button(
                        onClick = {
                            val trimmed = customDeedInput.trim()
                            if (trimmed.isNotEmpty()) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                customDeedInput = ""
                                scope.launch {
                                    val next = withContext(Dispatchers.IO) {
                                        NoorSupporterStore.addPledge(context, trimmed, "CUSTOM")
                                    }
                                    state = next
                                }
                            }
                        },
                        enabled = customDeedInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                        modifier = Modifier.height(48.dp).testTag("supporter_add_deed_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }

                if (state.pledges.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.pledges.take(4).forEach { pledge ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SemanticSuccess.copy(alpha = 0.10f))
                                    .border(1.dp, SemanticSuccess.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SemanticSuccess, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = pledge.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            val next = withContext(Dispatchers.IO) {
                                                NoorSupporterStore.removePledge(context, pledge.id)
                                            }
                                            state = next
                                        }
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = L10n.pick(lang, "حذف", "Remove"),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Real Navigation CTAs: Share NOOR as Sadaqah Jariyah OR Contact Support
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenShareInvite,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("supporter_open_share_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(L10n.pick(lang, "انشر نور للخير", "Share for Ajr"), fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenSupport,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("supporter_open_support_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(L10n.pick(lang, "تواصل لدعم نور", "Support & Contact"), fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }
}
