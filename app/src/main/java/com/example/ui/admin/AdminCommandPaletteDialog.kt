package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.cloud.CmsContentDoc
import com.example.data.cloud.UserAccountDoc
import com.example.data.quran.CustomReciterItem
import com.example.ui.components.Icon
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage

private data class CommandPaletteEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val accent: Color,
    val icon: ImageVector,
    val onSelect: () -> Unit
)

/**
 * Super Admin Command Palette (Quick Jump & Instant Action Launcher).
 * Searches across sections, live users, CMS content, custom reciters, and executive actions.
 */
@Composable
fun AdminCommandPaletteDialog(
    users: List<UserAccountDoc>,
    cmsItems: List<CmsContentDoc>,
    reciters: List<CustomReciterItem>,
    onNavigateTab: (Int) -> Unit,
    onOpenAdsMessaging: (Int) -> Unit,
    onCreateQuickSnapshot: () -> Unit,
    onRefreshMetrics: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    var query by remember { mutableStateOf("") }

    val baseEntries = remember(lang) {
        listOf(
            CommandPaletteEntry(
                id = "nav_overview",
                title = L10n.pick(lang, "لوحة القيادة العامة", "Executive Overview"),
                subtitle = L10n.pick(lang, "الإحصائيات والاحتفاظ والنمو", "KPIs, retention & growth"),
                badge = L10n.pick(lang, "قسم", "TAB"),
                accent = AdminPalette.AccentCyan,
                icon = Icons.Rounded.Dashboard,
                onSelect = { onNavigateTab(0); onDismiss() }
            ),
            CommandPaletteEntry(
                id = "nav_control",
                title = L10n.pick(lang, "استوديو المظهر والتحكم", "Theme & Control Studio"),
                subtitle = L10n.pick(lang, "معاينة الهاتفين والمفاتيح الحية", "Dual preview & feature flags"),
                badge = L10n.pick(lang, "قسم", "TAB"),
                accent = AdminPalette.GoldLuxe,
                icon = Icons.Rounded.Tune,
                onSelect = { onNavigateTab(3); onDismiss() }
            ),
            CommandPaletteEntry(
                id = "nav_competitions",
                title = L10n.pick(lang, "المسابقات والمتقدمون", "Competitions & Applicants"),
                subtitle = L10n.pick(lang, "إدارة المسابقات والشهادات", "Review entries & certificates"),
                badge = L10n.pick(lang, "قسم", "TAB"),
                accent = AdminPalette.GoldLuxe,
                icon = Icons.Rounded.EmojiEvents,
                onSelect = { onNavigateTab(7); onDismiss() }
            ),
            CommandPaletteEntry(
                id = "nav_users",
                title = L10n.pick(lang, "إدارة المستخدمين", "Users Directory"),
                subtitle = L10n.pick(lang, "التوثيق والصلاحيات والموقع", "Verification & roles"),
                badge = L10n.pick(lang, "قسم", "TAB"),
                accent = AdminPalette.AccentIndigo,
                icon = Icons.Rounded.Group,
                onSelect = { onNavigateTab(1); onDismiss() }
            ),
            CommandPaletteEntry(
                id = "nav_reciters",
                title = L10n.pick(lang, "استوديو القرّاء والصوتيات", "Reciters Studio"),
                subtitle = L10n.pick(lang, "القرّاء المخصصون والتلاوات", "Custom reciters & tracks"),
                badge = L10n.pick(lang, "قسم", "TAB"),
                accent = AdminPalette.AccentEmerald,
                icon = Icons.Rounded.GraphicEq,
                onSelect = { onNavigateTab(6); onDismiss() }
            ),
            CommandPaletteEntry(
                id = "nav_cms",
                title = L10n.pick(lang, "إدارة المحتوى (CMS)", "CMS Content Studio"),
                subtitle = L10n.pick(lang, "الأذكار والمقالات والمسودات", "Articles, adhkar & drafts"),
                badge = L10n.pick(lang, "قسم", "TAB"),
                accent = AdminPalette.AccentCyan,
                icon = Icons.Rounded.LibraryBooks,
                onSelect = { onNavigateTab(2); onDismiss() }
            ),
            CommandPaletteEntry(
                id = "nav_ads",
                title = L10n.pick(lang, "بطاقات الإعلانات والبث", "Ads & Broadcast Cards"),
                subtitle = L10n.pick(lang, "نشر وإدارة الإعلانات", "Publish & track ad cards"),
                badge = L10n.pick(lang, "بث", "ADS"),
                accent = AdminPalette.AccentAmber,
                icon = Icons.Rounded.Campaign,
                onSelect = { onOpenAdsMessaging(0); onDismiss() }
            ),
            CommandPaletteEntry(
                id = "nav_messaging",
                title = L10n.pick(lang, "إرسال رسالة للمستخدمين", "Message Users"),
                subtitle = L10n.pick(lang, "رسائل إدارية وتنبيهات مباشرة", "Direct admin broadcasts"),
                badge = L10n.pick(lang, "رسائل", "MSG"),
                accent = AdminPalette.AccentAmber,
                icon = Icons.Rounded.AutoAwesome,
                onSelect = { onOpenAdsMessaging(1); onDismiss() }
            ),
            CommandPaletteEntry(
                id = "nav_security",
                title = L10n.pick(lang, "الأمان ونقاط الاستعادة", "Security & Snapshots"),
                subtitle = L10n.pick(lang, "مؤشر الأمان وعارض الفروق", "Posture score & diff inspector"),
                badge = L10n.pick(lang, "أمان", "SEC"),
                accent = AdminPalette.AccentRose,
                icon = Icons.Rounded.Security,
                onSelect = { onNavigateTab(4); onDismiss() }
            ),
            CommandPaletteEntry(
                id = "act_snapshot",
                title = L10n.pick(lang, "إنشاء نقطة استعادة سريعة الآن", "Create Quick Rollback Snapshot"),
                subtitle = L10n.pick(lang, "حفظ نسخة فورية قبل التعديل", "Instant safety backup checkpoint"),
                badge = L10n.pick(lang, "أمر", "RUN"),
                accent = AdminPalette.AccentEmerald,
                icon = Icons.Rounded.Backup,
                onSelect = { onCreateQuickSnapshot(); onDismiss() }
            ),
            CommandPaletteEntry(
                id = "act_refresh",
                title = L10n.pick(lang, "تحديث مقاييس النظام والتخزين", "Refresh System & Storage Metrics"),
                subtitle = L10n.pick(lang, "إعادة حساب التخزين والأداء الآن", "Recalculate local cache size"),
                badge = L10n.pick(lang, "أمر", "RUN"),
                accent = AdminPalette.AccentCyan,
                icon = Icons.Rounded.Refresh,
                onSelect = { onRefreshMetrics(); onDismiss() }
            ),
            CommandPaletteEntry(
                id = "act_theme",
                title = L10n.pick(lang, "معاينة الثيمات الليلي والنهاري", "Preview Dual Day/Night Themes"),
                subtitle = L10n.pick(lang, "فتح استوديو الهاتفين المزدوج", "Open live phone mockup preview"),
                badge = L10n.pick(lang, "مظهر", "UI"),
                accent = AdminPalette.GoldLuxe,
                icon = Icons.Rounded.Palette,
                onSelect = { onNavigateTab(3); onDismiss() }
            )
        )
    }

    val results = remember(query, baseEntries, users, cmsItems, reciters, lang) {
        val q = query.trim().lowercase()
        val matchedBase = if (q.isEmpty()) baseEntries else baseEntries.filter {
            it.title.lowercase().contains(q) ||
                it.subtitle.lowercase().contains(q) ||
                it.badge.lowercase().contains(q)
        }
        if (q.length < 2) {
            matchedBase
        } else {
            val matchedUsers = users.filter {
                it.displayName.lowercase().contains(q) || it.email.lowercase().contains(q)
            }.take(4).map { user ->
                CommandPaletteEntry(
                    id = "user_${user.uid}",
                    title = user.displayName.ifBlank { user.email },
                    subtitle = user.email,
                    badge = L10n.pick(lang, "مستخدم", "USER"),
                    accent = AdminPalette.AccentIndigo,
                    icon = Icons.Rounded.Person,
                    onSelect = { onNavigateTab(1); onDismiss() }
                )
            }
            val matchedCms = cmsItems.filter {
                it.titleAr.lowercase().contains(q) || it.titleEn.lowercase().contains(q)
            }.take(3).map { item ->
                CommandPaletteEntry(
                    id = "cms_${item.id}",
                    title = L10n.pick(lang, item.titleAr, item.titleEn).ifBlank { item.id },
                    subtitle = item.status,
                    badge = "CMS",
                    accent = AdminPalette.AccentCyan,
                    icon = Icons.Rounded.LibraryBooks,
                    onSelect = { onNavigateTab(2); onDismiss() }
                )
            }
            val matchedReciters = reciters.filter {
                it.nameAr.lowercase().contains(q) || it.nameEn.lowercase().contains(q)
            }.take(3).map { rec ->
                CommandPaletteEntry(
                    id = "rec_${rec.id}",
                    title = L10n.pick(lang, rec.nameAr, rec.nameEn),
                    subtitle = L10n.pick(lang, "قارئ مخصص", "Custom Reciter"),
                    badge = L10n.pick(lang, "قارئ", "REC"),
                    accent = AdminPalette.AccentEmerald,
                    icon = Icons.Rounded.GraphicEq,
                    onSelect = { onNavigateTab(6); onDismiss() }
                )
            }
            matchedBase + matchedUsers + matchedCms + matchedReciters
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF0A1622),
            border = BorderStroke(1.dp, AdminPalette.GoldLuxe.copy(alpha = 0.45f)),
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("admin_command_palette_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(AdminPalette.GoldLuxe.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = AdminPalette.GoldLuxe, modifier = Modifier.size(18.dp))
                        }
                        Column {
                            Text(
                                text = L10n.pick(lang, "لوحة الأوامر السريعة", "Quick Command Palette"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = AdminPalette.TextPrimary
                            )
                            Text(
                                text = L10n.pick(lang, "ابحث في الأقسام والمستخدمين والقرّاء والأوامر", "Jump to tabs, users, reciters & instant actions"),
                                style = MaterialTheme.typography.labelSmall,
                                color = AdminPalette.TextSecondary
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = L10n.pick(lang, "إغلاق", "Close"), tint = AdminPalette.TextSecondary)
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(L10n.pick(lang, "اكتب اسم قسم، مستخدم، قارئ، أو أمر...", "Type section, user, reciter, or action..."))
                    },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = AdminPalette.GoldLuxe) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .testTag("admin_command_palette_input"),
                    shape = RoundedCornerShape(14.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                if (results.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = L10n.pick(lang, "لا توجد نتائج مطابقة لبحثك.", "No matching commands or records."),
                            style = MaterialTheme.typography.bodySmall,
                            color = AdminPalette.TextMuted
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(results, key = { it.id }) { entry ->
                            Surface(
                                onClick = entry.onSelect,
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.05f),
                                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.09f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(entry.accent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(entry.icon, contentDescription = null, tint = entry.accent, modifier = Modifier.size(18.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = AdminPalette.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = entry.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AdminPalette.TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = entry.accent.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = entry.badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = entry.accent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
