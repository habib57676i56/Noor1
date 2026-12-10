package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.security.PrivateDuaEntry
import com.example.security.PrivateDuaVault
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.LocalNoorColors

/**
 * Interactive Dialog for Personal Encrypted Duas Vault (خزنة دعائي الخاص).
 * Encrypts entries at rest with AES-256-GCM + context AAD and verifies per-record HKDF HMAC-SHA256 seals.
 */
@Composable
fun PrivateDuaVaultDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current

    var entries by remember { mutableStateOf(PrivateDuaVault.loadAll(context)) }
    var titleInput by remember { mutableStateOf("") }
    var bodyInput by remember { mutableStateOf("") }
    val presetTags = remember(lang) {
        listOf(
            L10n.pick(lang, "للوالدين", "Parents"),
            L10n.pick(lang, "للشفاء والعافية", "Healing"),
            L10n.pick(lang, "للرزق والبركة", "Rizq"),
            L10n.pick(lang, "للذرية والأهل", "Family"),
            L10n.pick(lang, "دعاء عام", "General")
        )
    }
    var selectedTag by remember(presetTags) { mutableStateOf(presetTags.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("private_dua_vault_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = noorColors.goldAccent)
                Column {
                    Text(
                        text = L10n.pick(lang, "خزنة دعائي الخاص المشفّرة", "Private Encrypted Duas Vault"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = L10n.pick(lang, "AES-256-GCM + ختم HMAC-SHA256", "AES-256-GCM + HKDF HMAC-SHA256 Sealed"),
                        style = MaterialTheme.typography.labelSmall,
                        color = noorColors.emeraldAccent
                    )
                }
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .testTag("private_dua_list"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(presetTags) { tag ->
                            val isSel = selectedTag == tag
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSel) noorColors.goldAccent.copy(alpha = 0.22f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    )
                                    .border(
                                        1.dp,
                                        if (isSel) noorColors.goldAccent else noorColors.glassBorderBottom,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { selectedTag = tag }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSel) noorColors.goldAccent else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        singleLine = true,
                        label = { Text(L10n.pick(lang, "عنوان الدعاء (اختياري)", "Title (optional)")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("private_dua_title_input")
                    )
                }

                item {
                    OutlinedTextField(
                        value = bodyInput,
                        onValueChange = { bodyInput = it },
                        minLines = 2,
                        maxLines = 4,
                        label = { Text(L10n.pick(lang, "اكتب دعاءك ومناجاتك الخاصة...", "Write your private personal dua...")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("private_dua_body_input")
                    )
                }

                item {
                    Button(
                        onClick = {
                            val added = PrivateDuaVault.addDua(
                                context = context,
                                title = titleInput,
                                text = bodyInput,
                                categoryTag = selectedTag
                            )
                            if (added != null) {
                                entries = PrivateDuaVault.loadAll(context)
                                titleInput = ""
                                bodyInput = ""
                            }
                        },
                        enabled = bodyInput.trim().isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("private_dua_add_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(L10n.pick(lang, "حفظ في الخزنة المشفّرة", "Save to Encrypted Vault"))
                    }
                }

                if (entries.isEmpty()) {
                    item {
                        Text(
                            text = L10n.pick(
                                lang,
                                "خزنتك جاهزة — أدعيتك تُشفّر بمفتاح جهازك ولا تغادر هاتفك.",
                                "Your vault is ready — personal duas are encrypted on-device with Keystore protection."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                } else {
                    items(entries, key = { it.id }) { entry: PrivateDuaEntry ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
                                .border(
                                    1.dp,
                                    if (entry.integrityVerified) noorColors.emeraldAccent.copy(alpha = 0.35f) else Color(0xFFEF4444),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(10.dp)
                                .testTag("private_dua_item_${entry.id}")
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
                                        imageVector = if (entry.integrityVerified) Icons.Rounded.VerifiedUser else Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = if (entry.integrityVerified) noorColors.emeraldAccent else Color(0xFFEF4444),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${entry.title} · ${entry.categoryTag}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = noorColors.goldAccent
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = { entries = PrivateDuaVault.toggleFavorite(context, entry.id) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (entry.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = "Favorite",
                                            tint = if (entry.isFavorite) noorColors.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { entries = PrivateDuaVault.deleteDua(context, entry.id) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = entry.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("private_dua_close_btn")
            ) {
                Text(L10n.pick(lang, "إغلاق", "Done"))
            }
        }
    )
}
