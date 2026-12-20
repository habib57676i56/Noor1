package com.example.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Emergency
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.cloud.AdCardDoc
import com.example.data.cloud.AppAnnouncementDoc
import com.example.data.cloud.CmsContentDoc
import com.example.data.cloud.GlobalAppConfigDoc
import com.example.data.cloud.SupportTicketDoc
import com.example.data.cloud.UserAccountDoc
import com.example.data.quran.CustomReciterItem
import com.example.domain.astronomy.CosmicEarthGlobeEngine
import com.example.ui.components.Icon
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import kotlin.math.abs

/**
 * #2 — Dry-Run Sandbox Preview before publishing.
 * Shows an accurate phone mockup of how the current draftConfig's Urgent Ticker,
 * Maintenance Screen, or Seasonal Event banner will look to real users before going live.
 */
@Composable
fun AdminDryRunSandboxPreviewCard(
    draftConfig: GlobalAppConfigDoc,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    var previewTab by remember { mutableIntStateOf(0) } // 0 = Ticker, 1 = Maintenance, 2 = Season

    AdminPanelCard(
        modifier = modifier.testTag("admin_dryrun_sandbox_card"),
        accentBorder = AdminPalette.AccentIndigo.copy(alpha = 0.50f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.PhoneAndroid, null, tint = AdminPalette.AccentIndigo)
                Column {
                    Text(
                        text = L10n.pick(lang, "محاكي المعاينة قبل النشر (Sandbox)", "Dry-Run Sandbox Preview"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(lang, "معاينة المسوّدة كما يراها المستخدم تماماً قبل التفعيل", "Preview draft states safely before publishing live"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            AdminStatusBadge(label = "DRY-RUN", color = AdminPalette.AccentIndigo)
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AdminFilterPill(label = L10n.pick(lang, "الشريط العاجل", "Ticker"), selected = previewTab == 0, onClick = { previewTab = 0 })
            AdminFilterPill(label = L10n.pick(lang, "شاشة الصيانة", "Maintenance"), selected = previewTab == 1, onClick = { previewTab = 1 })
            AdminFilterPill(label = L10n.pick(lang, "الموسم", "Season"), selected = previewTab == 2, onClick = { previewTab = 2 })
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Realistic Mini Phone Mockup Frame
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF071B17), Color(0xFF040D12))))
                .border(2.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(22.dp))
                .padding(16.dp)
        ) {
            when (previewTab) {
                0 -> {
                    val tickerText = L10n.pick(
                        lang,
                        draftConfig.urgentTickerAr.ifBlank { "لا يوجد نص في الشريط العاجل حالياً (أضفه من الإعدادات)" },
                        draftConfig.urgentTickerEn.ifBlank { "No urgent ticker text drafted yet." }
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (draftConfig.urgentTickerEnabled) AdminPalette.AccentAmber.copy(alpha = 0.22f)
                                    else Color.White.copy(alpha = 0.08f)
                                )
                                .border(
                                    1.dp,
                                    if (draftConfig.urgentTickerEnabled) AdminPalette.AccentAmber else AdminPalette.BorderSubtle,
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Campaign, null, tint = AdminPalette.GoldLuxe, modifier = Modifier.size(18.dp))
                            Text(
                                text = tickerText,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = if (draftConfig.urgentTickerEnabled) {
                                L10n.pick(lang, "الحالة: ظاهر للمستخدمين فور النشر", "Status: VISIBLE on publish")
                            } else {
                                L10n.pick(lang, "الحالة: مخفي (المفتاح متوقف)", "Status: HIDDEN (toggle is OFF)")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (draftConfig.urgentTickerEnabled) AdminPalette.AccentEmerald else AdminPalette.TextMuted
                        )
                    }
                }
                1 -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Warning, null, tint = AdminPalette.AccentRose, modifier = Modifier.size(30.dp))
                        Text(
                            text = L10n.pick(lang, "التطبيق في وضع الصيانة", "NOOR is Under Maintenance"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                draftConfig.maintenanceMessageAr.ifBlank { "نعمل على تحسين الخدمة وسنعود خلال دقائق." },
                                draftConfig.maintenanceMessageEn.ifBlank { "We are improving NOOR and will be right back." }
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center
                        )
                        AdminStatusBadge(
                            label = if (draftConfig.maintenanceMode) "LOCKED" else "PREVIEW ONLY",
                            color = if (draftConfig.maintenanceMode) AdminPalette.AccentRose else AdminPalette.AccentCyan
                        )
                    }
                }
                else -> {
                    val mode = draftConfig.seasonalEventMode.ifBlank { "none" }
                    val seasonTitle = when (mode) {
                        "ramadan" -> L10n.pick(lang, "رمضان مبارك 🌙", "Ramadan Mubarak 🌙")
                        "eid_fitr" -> L10n.pick(lang, "عيد فطر سعيد ✨", "Eid al-Fitr Mubarak ✨")
                        "eid_adha" -> L10n.pick(lang, "عيد أضحى مبارك 🕋", "Eid al-Adha Mubarak 🕋")
                        else -> L10n.pick(lang, "الوضع الاعتيادي", "Standard Season")
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(AdminPalette.GoldLuxe.copy(alpha = 0.14f))
                            .border(1.dp, AdminPalette.GoldLuxe.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(seasonTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = AdminPalette.GoldLuxe)
                        Text(
                            text = "${draftConfig.appNameAr} · ${draftConfig.themePreset}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }
}

private data class HygieneFinding(
    val title: String,
    val count: Int,
    val severityColor: Color
)

/**
 * #3 — Database Hygiene & Duplicate Profiler.
 * Scans real Firestore & local collections for duplicate emails, blank names,
 * fallback coordinates, blank CMS entries, duplicate reciters & duplicate ad titles.
 */
@Composable
fun AdminDbHygieneProfilerCard(
    users: List<UserAccountDoc>,
    cmsItems: List<CmsContentDoc>,
    reciters: List<CustomReciterItem>,
    adCards: List<AdCardDoc>,
    tickets: List<SupportTicketDoc>,
    announcements: List<AppAnnouncementDoc>,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current

    val analysis = remember(users, cmsItems, reciters, adCards, tickets, announcements) {
        val dupEmails = users
            .map { it.email.trim().lowercase() }
            .filter { it.isNotBlank() }
            .groupingBy { it }.eachCount()
            .count { it.value > 1 }
        val blankUserNames = users.count { it.displayName.isBlank() }
        val defaultCoords = users.count {
            abs(it.latitude - CosmicEarthGlobeEngine.KAABA_LAT) < 0.0005 &&
                abs(it.longitude - CosmicEarthGlobeEngine.KAABA_LON) < 0.0005 &&
                it.cityName.contains("makkah", true)
        }
        val blankCms = cmsItems.count { it.bodyAr.isBlank() || it.titleAr.isBlank() }
        val dupReciters = reciters
            .map { it.nameAr.trim().lowercase() }
            .filter { it.isNotBlank() }
            .groupingBy { it }.eachCount()
            .count { it.value > 1 }
        val dupAds = adCards
            .map { it.titleAr.trim().lowercase() }
            .filter { it.isNotBlank() }
            .groupingBy { it }.eachCount()
            .count { it.value > 1 }

        val findings = listOf(
            HygieneFinding(L10n.pick(lang, "إيميلات مستخدمين مكررة", "Duplicate user emails"), dupEmails, AdminPalette.AccentRose),
            HygieneFinding(L10n.pick(lang, "مستخدمون بلا اسم معروض", "Blank display names"), blankUserNames, AdminPalette.AccentAmber),
            HygieneFinding(L10n.pick(lang, "إحداثيات افتراضية (مكة)", "Default fallback coords"), defaultCoords, AdminPalette.AccentCyan),
            HygieneFinding(L10n.pick(lang, "محتوى CMS ناقص النص", "Incomplete CMS items"), blankCms, AdminPalette.AccentAmber),
            HygieneFinding(L10n.pick(lang, "أسماء قراء مكررة", "Duplicate reciter names"), dupReciters, AdminPalette.AccentRose),
            HygieneFinding(L10n.pick(lang, "عناوين إعلانات مكررة", "Duplicate ad titles"), dupAds, AdminPalette.AccentAmber)
        ).filter { it.count > 0 }

        val penalty = (dupEmails * 18) + (blankCms * 6) + (dupReciters * 10) + (dupAds * 6) + (blankUserNames * 3)
        val score = (100 - penalty).coerceIn(25, 100)
        score to findings
    }

    val (qualityScore, findings) = analysis
    val collections = remember(users, cmsItems, reciters, adCards, tickets, announcements) {
        listOf(
            L10n.pick(lang, "المستخدمون", "Users") to users.size,
            L10n.pick(lang, "المحتوى", "CMS") to cmsItems.size,
            L10n.pick(lang, "القراء", "Reciters") to reciters.size,
            L10n.pick(lang, "الإعلانات", "Ads") to adCards.size,
            L10n.pick(lang, "التذاكر", "Tickets") to tickets.size,
            L10n.pick(lang, "البث العام", "Broadcasts") to announcements.size
        )
    }

    AdminPanelCard(
        modifier = modifier.testTag("admin_db_hygiene_card"),
        accentBorder = if (findings.isEmpty()) AdminPalette.AccentEmerald.copy(alpha = 0.45f) else AdminPalette.AccentAmber.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.CleaningServices, null, tint = AdminPalette.AccentCyan)
                Column {
                    Text(
                        text = L10n.pick(lang, "فاحص جودة وتكرار السجلات", "DB Hygiene & Duplicate Profiler"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(lang, "فحص حي لنظافة قاعدة البيانات وحجم الأقسام", "Live scan for duplicates, blanks & collection sizes"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            AdminStatusBadge(
                label = "$qualityScore%",
                color = if (qualityScore >= 90) AdminPalette.AccentEmerald else if (qualityScore >= 70) AdminPalette.AccentAmber else AdminPalette.AccentRose
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Collection size pills
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            collections.take(3).forEach { (name, count) ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("$count", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = AdminPalette.AccentCyan)
                    Text(name, style = MaterialTheme.typography.labelSmall, color = AdminPalette.TextSecondary, maxLines = 1)
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            collections.drop(3).forEach { (name, count) ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("$count", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = AdminPalette.GoldLuxe)
                    Text(name, style = MaterialTheme.typography.labelSmall, color = AdminPalette.TextSecondary, maxLines = 1)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (findings.isEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.CheckCircle, null, tint = AdminPalette.AccentEmerald, modifier = Modifier.size(18.dp))
                Text(
                    text = L10n.pick(lang, "قاعدة البيانات نظيفة تماماً — لا توجد تكرارات أو حقول ناقصة.", "Clean database — zero duplicates or missing critical fields."),
                    style = MaterialTheme.typography.labelSmall,
                    color = AdminPalette.AccentEmerald
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                findings.forEach { f ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .background(f.severityColor.copy(alpha = 0.10f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(f.title, style = MaterialTheme.typography.labelSmall, color = AdminPalette.TextPrimary)
                        Text("${f.count}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = f.severityColor)
                    }
                }
            }
        }
    }
}

/**
 * #4 — Emergency Response Playbook.
 * 3 one-tap coordinated playbooks that snapshot current state first, then deploy
 * maintenance/ticker/announcement together, with a 1-tap Instant Rollback button.
 */
@Composable
fun AdminEmergencyPlaybookCard(
    liveConfig: GlobalAppConfigDoc,
    isSuperAdmin: Boolean,
    onRequireMfa: (() -> Unit) -> Unit,
    onCreateSafetySnapshot: (String) -> Unit,
    onApplyLiveConfig: (GlobalAppConfigDoc) -> Unit,
    onPublishEmergencyAnnouncement: (String, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    var previousConfig by remember { mutableStateOf<GlobalAppConfigDoc?>(null) }
    var activePlaybookLabel by remember { mutableStateOf<String?>(null) }

    fun trigger(label: String, action: () -> Unit) {
        onRequireMfa {
            previousConfig = liveConfig
            onCreateSafetySnapshot("Pre-Playbook: $label")
            action()
            activePlaybookLabel = label
        }
    }

    AdminPanelCard(
        modifier = modifier.testTag("admin_emergency_playbook_card"),
        accentBorder = AdminPalette.AccentRose.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Emergency, null, tint = AdminPalette.AccentRose)
                Column {
                    Text(
                        text = L10n.pick(lang, "مركز استجابة الطوارئ (Playbook)", "Emergency Broadcast Playbook"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                    Text(
                        text = L10n.pick(lang, "3 سيناريوهات فورية مع لقطة أمان وتراجع بلمسة واحدة", "3 rapid scenarios with auto-snapshot & instant rollback"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            AdminStatusBadge(
                label = if (activePlaybookLabel != null) "ACTIVE" else "READY",
                color = if (activePlaybookLabel != null) AdminPalette.AccentRose else AdminPalette.AccentEmerald
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Button(
                onClick = {
                    trigger(L10n.pick(lang, "صيانة طارئة", "Emergency Maintenance")) {
                        onApplyLiveConfig(
                            liveConfig.copy(
                                maintenanceMode = true,
                                maintenanceMessageAr = "نجري صيانة طارئة سريعة لضمان استقرار التطبيق وسنعود خلال دقائق.",
                                maintenanceMessageEn = "Emergency maintenance is underway to keep NOOR stable. Back shortly.",
                                urgentTickerEnabled = true,
                                urgentTickerAr = "تنبيه: صيانة طارئة جارية حالياً.",
                                urgentTickerEn = "Notice: Emergency maintenance in progress."
                            )
                        )
                    }
                },
                enabled = isSuperAdmin,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AdminPalette.AccentRose, contentColor = Color.White)
            ) {
                Text(L10n.pick(lang, "1 · تفعيل صيانة طارئة + نسخة أمان", "1 · Emergency Maintenance + Snapshot"), fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }

            OutlinedButton(
                onClick = {
                    trigger(L10n.pick(lang, "تحديث عاجل", "Urgent Update")) {
                        val ar = "يتوفر تحديث عاجل يحسّن الأداء ودقة مواقيت الصلاة — يُرجى التحديث الآن."
                        val en = "An urgent update improves stability & prayer time accuracy — please update now."
                        onApplyLiveConfig(
                            liveConfig.copy(
                                urgentTickerEnabled = true,
                                urgentTickerAr = ar,
                                urgentTickerEn = en
                            )
                        )
                        onPublishEmergencyAnnouncement("تحديث عاجل موصى به", "Urgent Update Recommended", ar, en)
                    }
                },
                enabled = isSuperAdmin,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(L10n.pick(lang, "2 · بث تنبيه تحديث عاجل للجميع", "2 · Broadcast Urgent Update Alert"), color = AdminPalette.AccentAmber, fontWeight = FontWeight.Bold, maxLines = 1)
            }

            OutlinedButton(
                onClick = {
                    trigger(L10n.pick(lang, "إشعار توضيحي", "Advisory Notice")) {
                        onApplyLiveConfig(
                            liveConfig.copy(
                                urgentTickerEnabled = true,
                                urgentTickerAr = "نحيطكم علماً بأننا نعمل على تحسين تجربة الاستماع والتصفح اليوم.",
                                urgentTickerEn = "Advisory: We are optimizing audio & browsing speed today."
                            )
                        )
                    }
                },
                enabled = isSuperAdmin,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(L10n.pick(lang, "3 · شريط توضيحي هادئ دون قفل التطبيق", "3 · Calm Advisory Ticker (No Lockout)"), color = AdminPalette.AccentCyan, fontWeight = FontWeight.Bold, maxLines = 1)
            }

            if (previousConfig != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Button(
                    onClick = {
                        val restore = previousConfig ?: return@Button
                        onApplyLiveConfig(restore)
                        previousConfig = null
                        activePlaybookLabel = null
                    },
                    enabled = isSuperAdmin,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AdminPalette.AccentEmerald, contentColor = Color(0xFF031B14))
                ) {
                    Icon(Icons.Rounded.Restore, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(L10n.pick(lang, "تراجع فوري واستعادة الوضع السابق", "Instant Rollback to Previous State"), fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
