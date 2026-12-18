package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.AdhanCatalog
import com.example.audio.AdhanVoiceOption
import com.example.data.local.prefs.UserPreferences
import com.example.domain.model.AppLanguage
import com.example.notifications.NoorAlarmScheduler
import com.example.notifications.NoorNotificationHelper
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.viewmodel.NoorViewModel
import java.util.Locale

private data class SpiritualReminderConfig(
    val type: String,
    val titleAr: String,
    val titleEn: String,
    val titleUz: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val subtitleUz: String,
    val icon: ImageVector,
    val accentColor: Color,
    val enabled: Boolean,
    val hour: Int,
    val minute: Int,
    val soundId: String,
    val presets: List<Pair<Int, Int>>
)

/**
 * Liquid Glass panel for Morning Prayer/Adhkar, Evening Adhkar, and Tahajjud/Qiyam Al-Layl reminders
 * with editable times, built-in Islamic voices, and zero-permission device audio import.
 */
@Composable
fun SpiritualRemindersStudioSection(
    prefs: UserPreferences,
    viewModel: NoorViewModel,
    onRequestNotificationPermission: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    val previewingVoiceId by viewModel.previewingAdhanVoiceId.collectAsStateWithLifecycle()

    val allVoices = remember(prefs.customAdhanRecords) {
        AdhanCatalog.reminderVoices(prefs.customAdhanRecords, context = null)
    }
    val sahurAllVoices = remember(prefs.customAdhanRecords) {
        AdhanCatalog.sahurVoices(prefs.customAdhanRecords, context = null)
    }

    var editingTimeFor by remember { mutableStateOf<SpiritualReminderConfig?>(null) }
    var editingSoundFor by remember { mutableStateOf<SpiritualReminderConfig?>(null) }
    var pendingImportType by remember { mutableStateOf<String?>(null) }

    // Zero-permission Storage Access Framework audio picker (MP3, M4A, WAV, OGG)
    val importAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val targetType = pendingImportType
        pendingImportType = null
        if (uri != null && targetType != null) {
            viewModel.importCustomReminderSound(targetType, uri)
        }
    }

    val reminderConfigs = listOf(
        SpiritualReminderConfig(
            type = "morning",
            titleAr = "تذكير صلاة الصبح وأذكار الصباح",
            titleEn = "Morning Prayer & Adhkar",
            titleUz = "Bomdod va tonggi zikrlar",
            subtitleAr = "تذكير يومي لصلاة الصبح وأذكار الصباح بصوتك المختار",
            subtitleEn = "Daily morning prayer & fortress adhkar alert",
            subtitleUz = "Har kungi Bomdod va tonggi zikr eslatmasi",
            icon = Icons.Rounded.WbTwilight,
            accentColor = Color(0xFFF59E0B),
            enabled = prefs.morningAdhkarReminderEnabled,
            hour = prefs.morningAdhkarHour,
            minute = prefs.morningAdhkarMinute,
            soundId = prefs.morningReminderSoundId,
            presets = listOf(5 to 0, 5 to 30, 6 to 0, 6 to 30)
        ),
        SpiritualReminderConfig(
            type = "evening",
            titleAr = "تذكير المساء وأذكار المساء",
            titleEn = "Evening Adhkar Reminder",
            titleUz = "Kechki zikrlar eslatmasi",
            subtitleAr = "تذكير يومي لأذكار المساء والسكينة في الوقت الذي تحدده",
            subtitleEn = "Daily evening remembrance & tranquility alert",
            subtitleUz = "Har kungi kechki zikr va sokinlik eslatmasi",
            icon = Icons.Rounded.WbSunny,
            accentColor = Color(0xFFFB923C),
            enabled = prefs.eveningAdhkarReminderEnabled,
            hour = prefs.eveningAdhkarHour,
            minute = prefs.eveningAdhkarMinute,
            soundId = prefs.eveningReminderSoundId,
            presets = listOf(16 to 30, 17 to 0, 17 to 30, 18 to 0)
        ),
        SpiritualReminderConfig(
            type = "tahajjud",
            titleAr = "تذكير صلاة التهجد وقيام الليل",
            titleEn = "Tahajjud & Qiyam Al-Layl",
            titleUz = "Tahajjud va tungi namoz (Qiyomul-layl)",
            subtitleAr = "تنبيه خاص للثلث الأخير من الليل وقيام الليل بصوت مخصص",
            subtitleEn = "Wake up in the blessed last third of the night",
            subtitleUz = "Kechaning muborak so'nggi uchdan birida uyg'oning",
            icon = Icons.Rounded.NightsStay,
            accentColor = noorColors.goldAccent,
            enabled = prefs.tahajjudReminderEnabled,
            hour = prefs.tahajjudReminderHour,
            minute = prefs.tahajjudReminderMinute,
            soundId = prefs.tahajjudReminderSoundId,
            presets = listOf(2 to 0, 2 to 30, 3 to 0, 3 to 30)
        )
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        NoorSectionHeader(
            title = L10n.pick(
                lang,
                "تذكيرات الصباح والمساء والتهجد (بصوت مخصص)",
                "Morning, Evening & Tahajjud Reminders",
                "Tonggi, Kechki va Tahajjud eslatmalari"
            )
        )

        reminderConfigs.forEach { cfg ->
            val selectedVoice = remember(cfg.soundId, allVoices) {
                allVoices.firstOrNull { it.id == cfg.soundId } ?: allVoices.first()
            }
            val voiceLabel = L10n.pick(lang, selectedVoice.nameAr, selectedVoice.nameEn)
            val isPreviewingThis = previewingVoiceId == selectedVoice.id

            LiquidGlassCard(
                goldBorder = cfg.type == "tahajjud" && cfg.enabled,
                strong = cfg.type == "tahajjud",
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.testTag("reminder_card_${cfg.type}")
            ) {
                // Header row with icon, title, subtitle, and master switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(cfg.accentColor.copy(alpha = 0.34f), cfg.accentColor.copy(alpha = 0.08f))
                                )
                            )
                            .border(1.dp, cfg.accentColor.copy(alpha = 0.55f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = cfg.icon,
                            contentDescription = null,
                            tint = cfg.accentColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = L10n.pick(lang, cfg.titleAr, cfg.titleEn, cfg.titleUz),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (cfg.type == "tahajjud") noorColors.goldAccent else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = L10n.pick(lang, cfg.subtitleAr, cfg.subtitleEn, cfg.subtitleUz),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Switch(
                        checked = cfg.enabled,
                        onCheckedChange = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !NoorNotificationHelper.hasNotificationPermission(context)
                            ) {
                                onRequestNotificationPermission()
                            }
                            viewModel.setReminder(cfg.type, enabled, cfg.hour, cfg.minute)
                        },
                        modifier = Modifier.testTag("reminder_toggle_${cfg.type}")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Interactive Time & Custom Sound Glass Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Time selector pill
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (noorColors.isDark) Color(0x5212382E) else Color(0xD9E4F4EE)
                            )
                            .border(1.dp, noorColors.glassBorderBottom, RoundedCornerShape(16.dp))
                            .clickable { editingTimeFor = cfg }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("reminder_time_${cfg.type}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = noorColors.goldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = formatReminderTime(cfg.hour, cfg.minute, lang),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Custom Sound selector pill
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (noorColors.isDark) Color(0x5212382E) else Color(0xD9E4F4EE)
                            )
                            .border(1.dp, noorColors.goldAccent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            .clickable { editingSoundFor = cfg }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("reminder_sound_${cfg.type}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (selectedVoice.isCustomImported) Icons.Rounded.AudioFile else Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = noorColors.goldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = voiceLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Quick actions: Pick Sound from Device, Preview Sound, Test Alert Now
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassChip(
                        label = L10n.pick(lang, "تخصيص الصوت", "Custom Sound", "Maxsus ovoz"),
                        selected = false,
                        icon = Icons.Rounded.GraphicEq,
                        onClick = { editingSoundFor = cfg },
                        modifier = Modifier.weight(1f)
                    )
                    LiquidGlassChip(
                        label = if (isPreviewingThis) {
                            L10n.pick(lang, "إيقاف", "Stop", "To'xtatish")
                        } else {
                            L10n.pick(lang, "معاينة", "Preview", "Tinglash")
                        },
                        selected = isPreviewingThis,
                        icon = if (isPreviewingThis) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        onClick = {
                            if (isPreviewingThis) {
                                viewModel.stopAdhanPreview()
                            } else {
                                viewModel.previewOrStopAdhan(selectedVoice)
                            }
                        }
                    )
                    LiquidGlassChip(
                        label = L10n.pick(lang, "تجربة", "Test Alert", "Sinov"),
                        selected = false,
                        icon = Icons.Rounded.NotificationsActive,
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !NoorNotificationHelper.hasNotificationPermission(context)
                            ) {
                                onRequestNotificationPermission()
                            } else {
                                viewModel.sendTestReminderAlert(cfg.type)
                            }
                        },
                        modifier = Modifier.testTag("reminder_test_${cfg.type}")
                    )
                }
            }
        }

        // Tasbih & Adhkar Periodic / Daily Voice Reminder (Background audio with studio voice or custom audio)
        val tasbihConfig = remember(prefs, noorColors.goldAccent) {
            SpiritualReminderConfig(
                type = "tasbih",
                titleAr = "تذكير التسبيح والأذكار (بالصوت في الخلفية)",
                titleEn = "Tasbih & Adhkar Voice Reminder",
                titleUz = "Tasbeh va zikrlar ovozli eslatmasi",
                subtitleAr = "يذكّرك بالباقيات الصالحات بالصوت المختار يومياً أو كل عدة ساعات",
                subtitleEn = "Reminds you with your chosen voice daily or at repeating intervals",
                subtitleUz = "Tanlangan ovoz bilan har kuni yoki bir necha soatda eslatadi",
                icon = Icons.Rounded.AutoAwesome,
                accentColor = EmeraldBright,
                enabled = prefs.tasbihReminderEnabled,
                hour = prefs.tasbihReminderHour,
                minute = prefs.tasbihReminderMinute,
                soundId = prefs.tasbihReminderSoundId,
                presets = listOf(10 to 0, 15 to 0, 17 to 0, 21 to 0)
            )
        }
        val selectedTasbihVoice = remember(prefs.tasbihReminderSoundId, allVoices) {
            allVoices.firstOrNull { it.id == prefs.tasbihReminderSoundId } ?: allVoices.first()
        }
        val tasbihVoiceLabel = L10n.pick(lang, selectedTasbihVoice.nameAr, selectedTasbihVoice.nameEn)
        val isPreviewingTasbih = previewingVoiceId == selectedTasbihVoice.id

        LiquidGlassCard(
            goldBorder = prefs.tasbihReminderEnabled,
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.testTag("reminder_card_tasbih")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(EmeraldBright.copy(alpha = 0.34f), EmeraldBright.copy(alpha = 0.08f))
                            )
                        )
                        .border(1.dp, EmeraldBright.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = EmeraldBright,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = L10n.pick(lang, tasbihConfig.titleAr, tasbihConfig.titleEn, tasbihConfig.titleUz),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (prefs.tasbihReminderEnabled) EmeraldBright else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = L10n.pick(lang, tasbihConfig.subtitleAr, tasbihConfig.subtitleEn, tasbihConfig.subtitleUz),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Switch(
                    checked = prefs.tasbihReminderEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !NoorNotificationHelper.hasNotificationPermission(context)
                        ) {
                            onRequestNotificationPermission()
                        }
                        viewModel.setTasbihReminderConfig(
                            enabled = enabled,
                            hour = prefs.tasbihReminderHour,
                            minute = prefs.tasbihReminderMinute,
                            intervalMinutes = prefs.tasbihReminderIntervalMinutes
                        )
                    },
                    modifier = Modifier.testTag("reminder_toggle_tasbih")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (noorColors.isDark) Color(0x5212382E) else Color(0xD9E4F4EE)
                        )
                        .border(1.dp, noorColors.glassBorderBottom, RoundedCornerShape(16.dp))
                        .clickable { editingTimeFor = tasbihConfig }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("reminder_time_tasbih"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = noorColors.goldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = formatReminderTime(prefs.tasbihReminderHour, prefs.tasbihReminderMinute, lang),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (noorColors.isDark) Color(0x5212382E) else Color(0xD9E4F4EE)
                        )
                        .border(1.dp, noorColors.goldAccent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .clickable { editingSoundFor = tasbihConfig }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("reminder_sound_tasbih"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (selectedTasbihVoice.isCustomImported) Icons.Rounded.AudioFile else Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = noorColors.goldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = tasbihVoiceLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = L10n.pick(lang, "تكرار التنبيه التلقائي:", "Repeat Schedule:", "Takrorlash oralig'i:"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val intervalOptions = listOf(
                    0 to L10n.pick(lang, "يومياً", "Daily", "Har kuni"),
                    30 to L10n.pick(lang, "٣٠د", "30m", "30d"),
                    60 to L10n.pick(lang, "١س", "1h", "1s"),
                    120 to L10n.pick(lang, "٢س", "2h", "2s"),
                    240 to L10n.pick(lang, "٤س", "4h", "4s")
                )
                intervalOptions.forEach { (mins, label) ->
                    LiquidGlassChip(
                        label = label,
                        selected = prefs.tasbihReminderIntervalMinutes == mins,
                        onClick = {
                            viewModel.setTasbihReminderConfig(
                                enabled = prefs.tasbihReminderEnabled,
                                hour = prefs.tasbihReminderHour,
                                minute = prefs.tasbihReminderMinute,
                                intervalMinutes = mins
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tasbih_interval_$mins")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassChip(
                    label = L10n.pick(lang, "تخصيص الصوت", "Custom Sound", "Maxsus ovoz"),
                    selected = false,
                    icon = Icons.Rounded.GraphicEq,
                    onClick = { editingSoundFor = tasbihConfig },
                    modifier = Modifier.weight(1f)
                )
                LiquidGlassChip(
                    label = if (isPreviewingTasbih) {
                        L10n.pick(lang, "إيقاف", "Stop", "To'xtatish")
                    } else {
                        L10n.pick(lang, "معاينة", "Preview", "Tinglash")
                    },
                    selected = isPreviewingTasbih,
                    icon = if (isPreviewingTasbih) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    onClick = {
                        if (isPreviewingTasbih) {
                            viewModel.stopAdhanPreview()
                        } else {
                            viewModel.previewOrStopAdhan(selectedTasbihVoice)
                        }
                    },
                    modifier = Modifier.testTag("reminder_preview_tasbih")
                )
                LiquidGlassChip(
                    label = L10n.pick(lang, "تجربة", "Test Alert", "Sinov"),
                    selected = false,
                    icon = Icons.Rounded.NotificationsActive,
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !NoorNotificationHelper.hasNotificationPermission(context)
                        ) {
                            onRequestNotificationPermission()
                        } else {
                            viewModel.sendTestReminderAlert("tasbih")
                        }
                    },
                    modifier = Modifier.testTag("reminder_test_tasbih")
                )
            }
        }

        // Optional Friday Salawat Voice Reminder Card (صلِّ على النبي / صلِّ على النبي وذكّر غيرك)
        val fridayVoiceId = NoorAlarmScheduler.fridaySalawatVoiceId(prefs.fridaySalawatVariant)
        val selectedFridayVoice = remember(fridayVoiceId, allVoices) {
            allVoices.firstOrNull { it.id == fridayVoiceId } ?: allVoices.first()
        }
        val fridayConfig = remember(prefs, noorColors.goldAccent) {
            SpiritualReminderConfig(
                type = "friday_salawat",
                titleAr = "تذكير يوم الجمعة بالصلاة على النبي ﷺ (اختياري)",
                titleEn = "Optional Friday Salawat Voice Reminder",
                titleUz = "Juma kuni salovot aytish eslatmasi (ixtiyoriy)",
                subtitleAr = "تنبيه صوتي مخصص كل يوم جمعة بالصيغة التي تختارها",
                subtitleEn = "Weekly Friday voice reminder with your chosen Salawat phrase",
                subtitleUz = "Har juma tanlangan ibora bilan ovozli eslatma",
                icon = Icons.Rounded.Mosque,
                accentColor = noorColors.goldAccent,
                enabled = prefs.fridaySalawatEnabled,
                hour = prefs.fridaySalawatHour,
                minute = prefs.fridaySalawatMinute,
                soundId = fridayVoiceId,
                presets = listOf(9 to 0, 10 to 0, 11 to 30, 15 to 0)
            )
        }
        val isPreviewingFriday = previewingVoiceId == selectedFridayVoice.id

        LiquidGlassCard(
            goldBorder = prefs.fridaySalawatEnabled,
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.testTag("reminder_card_friday_salawat")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(noorColors.goldAccent.copy(alpha = 0.34f), noorColors.goldAccent.copy(alpha = 0.08f))
                            )
                        )
                        .border(1.dp, noorColors.goldAccent.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mosque,
                        contentDescription = null,
                        tint = noorColors.goldAccent,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = L10n.pick(lang, fridayConfig.titleAr, fridayConfig.titleEn, fridayConfig.titleUz),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (prefs.fridaySalawatEnabled) noorColors.goldAccent else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = L10n.pick(lang, fridayConfig.subtitleAr, fridayConfig.subtitleEn, fridayConfig.subtitleUz),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Switch(
                    checked = prefs.fridaySalawatEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !NoorNotificationHelper.hasNotificationPermission(context)
                        ) {
                            onRequestNotificationPermission()
                        }
                        viewModel.setFridaySalawatReminder(
                            enabled = enabled,
                            hour = prefs.fridaySalawatHour,
                            minute = prefs.fridaySalawatMinute,
                            variant = prefs.fridaySalawatVariant
                        )
                    },
                    modifier = Modifier.testTag("reminder_toggle_friday_salawat")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = L10n.pick(lang, "اختر صيغة النداء الصوتي ليوم الجمعة:", "Choose Friday Voice Phrase:", "Juma ovozli iborasini tanlang:"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassChip(
                    label = L10n.pick(lang, "صلِّ على النبي ﷺ", "Salawat on Prophet ﷺ", "Salovot ayting ﷺ"),
                    selected = prefs.fridaySalawatVariant == UserPreferences.FRIDAY_SALAWAT_VARIANT_ONLY,
                    onClick = {
                        viewModel.setFridaySalawatReminder(
                            enabled = prefs.fridaySalawatEnabled,
                            hour = prefs.fridaySalawatHour,
                            minute = prefs.fridaySalawatMinute,
                            variant = UserPreferences.FRIDAY_SALAWAT_VARIANT_ONLY
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("friday_salawat_variant_only")
                )
                LiquidGlassChip(
                    label = L10n.pick(lang, "صلِّ على النبي وذكّر غيرك ﷺ", "Salawat & Remind Others ﷺ", "Salovot va eslatma ﷺ"),
                    selected = prefs.fridaySalawatVariant != UserPreferences.FRIDAY_SALAWAT_VARIANT_ONLY,
                    onClick = {
                        viewModel.setFridaySalawatReminder(
                            enabled = prefs.fridaySalawatEnabled,
                            hour = prefs.fridaySalawatHour,
                            minute = prefs.fridaySalawatMinute,
                            variant = UserPreferences.FRIDAY_SALAWAT_VARIANT_SHARE
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("friday_salawat_variant_share")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (noorColors.isDark) Color(0x5212382E) else Color(0xD9E4F4EE)
                        )
                        .border(1.dp, noorColors.glassBorderBottom, RoundedCornerShape(16.dp))
                        .clickable { editingTimeFor = fridayConfig }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("reminder_time_friday_salawat"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = noorColors.goldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = formatReminderTime(prefs.fridaySalawatHour, prefs.fridaySalawatMinute, lang),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                LiquidGlassChip(
                    label = if (isPreviewingFriday) {
                        L10n.pick(lang, "إيقاف", "Stop", "To'xtatish")
                    } else {
                        L10n.pick(lang, "معاينة الصوت", "Preview", "Tinglash")
                    },
                    selected = isPreviewingFriday,
                    icon = if (isPreviewingFriday) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    onClick = {
                        if (isPreviewingFriday) {
                            viewModel.stopAdhanPreview()
                        } else {
                            viewModel.previewOrStopAdhan(selectedFridayVoice)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("reminder_preview_friday_salawat")
                )

                LiquidGlassChip(
                    label = L10n.pick(lang, "تجربة", "Test Alert", "Sinov"),
                    selected = false,
                    icon = Icons.Rounded.NotificationsActive,
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !NoorNotificationHelper.hasNotificationPermission(context)
                        ) {
                            onRequestNotificationPermission()
                        } else {
                            viewModel.sendTestReminderAlert("friday_salawat")
                        }
                    },
                    modifier = Modifier.testTag("reminder_test_friday_salawat")
                )
            }
        }

        // Blessed Pre-Fajr Sahur Reminder (strictly opt-in, defaults OFF until enabled)
        val sahurConfig = remember(prefs, noorColors.goldAccent) {
            SpiritualReminderConfig(
                type = "sahur",
                titleAr = "تذكير السحور المبارك (قبل الفجر)",
                titleEn = "Blessed Sahur Reminder (Pre-Fajr)",
                titleUz = "Saharlik eslatmasi (Bomdoddan oldin)",
                subtitleAr = "ينطلق تلقائياً قبل أذان الفجر بـ ${prefs.sahurMinutesBeforeFajr} دقيقة",
                subtitleEn = "Triggers automatically ${prefs.sahurMinutesBeforeFajr} min before Fajr",
                subtitleUz = "Bomdod azonidan ${prefs.sahurMinutesBeforeFajr} daqiqa oldin eslatadi",
                icon = Icons.Rounded.WbTwilight,
                accentColor = Color(0xFF38BDF8),
                enabled = prefs.sahurReminderEnabled,
                hour = 4,
                minute = 0,
                soundId = prefs.sahurReminderSoundId,
                presets = emptyList()
            )
        }
        val selectedSahurVoice = remember(prefs.sahurReminderSoundId, sahurAllVoices) {
            sahurAllVoices.firstOrNull { it.id == prefs.sahurReminderSoundId } ?: sahurAllVoices.first()
        }
        val sahurVoiceLabel = L10n.pick(lang, selectedSahurVoice.nameAr, selectedSahurVoice.nameEn)
        val isPreviewingSahur = previewingVoiceId == selectedSahurVoice.id

        LiquidGlassCard(
            goldBorder = prefs.sahurReminderEnabled,
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.testTag("reminder_card_sahur")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0xFF38BDF8).copy(alpha = 0.30f), Color(0xFF38BDF8).copy(alpha = 0.08f))
                            )
                        )
                        .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbTwilight,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = L10n.pick(
                            lang,
                            "تذكير السحور المبارك (قبل الفجر)",
                            "Blessed Sahur Reminder (Pre-Fajr)",
                            "Saharlik eslatmasi (Bomdoddan oldin)"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = noorColors.goldAccent
                    )
                    Text(
                        text = L10n.pick(
                            lang,
                            "ينطلق تلقائياً قبل أذان الفجر بـ ${prefs.sahurMinutesBeforeFajr} دقيقة",
                            "Triggers automatically ${prefs.sahurMinutesBeforeFajr} min before Fajr",
                            "Bomdod azonidan ${prefs.sahurMinutesBeforeFajr} daqiqa oldin eslatadi"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Switch(
                    checked = prefs.sahurReminderEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !NoorNotificationHelper.hasNotificationPermission(context)
                        ) {
                            onRequestNotificationPermission()
                        }
                        viewModel.setSahurReminder(enabled, prefs.sahurMinutesBeforeFajr)
                    },
                    modifier = Modifier.testTag("reminder_toggle_sahur")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Dedicated Sahur Sound Selector Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (noorColors.isDark) Color(0x5212382E) else Color(0xD9E4F4EE)
                    )
                    .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.50f), RoundedCornerShape(16.dp))
                    .clickable { editingSoundFor = sahurConfig }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("reminder_sound_sahur"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (selectedSahurVoice.isCustomImported) Icons.Rounded.AudioFile else Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = L10n.pick(lang, "صوت السحور المخصص", "Dedicated Sahur Sound", "Saharlik ovozi"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF38BDF8),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = sahurVoiceLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(30, 45, 60, 90).forEach { mins ->
                    LiquidGlassChip(
                        label = L10n.pick(lang, "${mins}د", "${mins}m"),
                        selected = prefs.sahurMinutesBeforeFajr == mins,
                        onClick = { viewModel.setSahurReminder(prefs.sahurReminderEnabled, mins) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sahur_lead_$mins")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassChip(
                    label = L10n.pick(lang, "أصوات السحور", "Sahur Sounds", "Saharlik ovozlari"),
                    selected = false,
                    icon = Icons.Rounded.GraphicEq,
                    onClick = { editingSoundFor = sahurConfig },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("reminder_pick_sound_sahur")
                )
                LiquidGlassChip(
                    label = if (isPreviewingSahur) {
                        L10n.pick(lang, "إيقاف", "Stop", "To'xtatish")
                    } else {
                        L10n.pick(lang, "معاينة", "Preview", "Tinglash")
                    },
                    selected = isPreviewingSahur,
                    icon = if (isPreviewingSahur) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    onClick = {
                        if (isPreviewingSahur) {
                            viewModel.stopAdhanPreview()
                        } else {
                            viewModel.previewOrStopAdhan(selectedSahurVoice)
                        }
                    },
                    modifier = Modifier.testTag("reminder_preview_sahur")
                )
                LiquidGlassChip(
                    label = L10n.pick(lang, "تجربة", "Test"),
                    selected = false,
                    icon = Icons.Rounded.NotificationsActive,
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !NoorNotificationHelper.hasNotificationPermission(context)
                        ) {
                            onRequestNotificationPermission()
                        } else {
                            viewModel.sendTestReminderAlert("sahur")
                        }
                    },
                    modifier = Modifier.testTag("reminder_test_sahur")
                )
            }
        }
    }

    // Time Picker Dialog
    editingTimeFor?.let { cfg ->
        ReminderTimePickerDialog(
            config = cfg,
            onDismiss = { editingTimeFor = null },
            onConfirm = { newHour, newMinute ->
                when (cfg.type) {
                    "tasbih" -> viewModel.setTasbihReminderConfig(
                        enabled = true,
                        hour = newHour,
                        minute = newMinute,
                        intervalMinutes = prefs.tasbihReminderIntervalMinutes
                    )
                    "friday_salawat" -> viewModel.setFridaySalawatReminder(
                        enabled = true,
                        hour = newHour,
                        minute = newMinute,
                        variant = prefs.fridaySalawatVariant
                    )
                    else -> viewModel.setReminder(cfg.type, true, newHour, newMinute)
                }
                editingTimeFor = null
            }
        )
    }

    // Custom Sound Picker Dialog (Dedicated Sahur Voices / Built-in Islamic Voices + Imported Custom Audio)
    editingSoundFor?.let { cfg ->
        val pickerVoices = if (cfg.type == "sahur") sahurAllVoices else allVoices
        ReminderSoundPickerDialog(
            config = cfg,
            allVoices = pickerVoices,
            selectedVoiceId = cfg.soundId,
            previewingVoiceId = previewingVoiceId,
            onSelectVoice = { voice ->
                viewModel.setReminderSound(cfg.type, voice.id)
                editingSoundFor = null
            },
            onPreviewVoice = { voice ->
                if (previewingVoiceId == voice.id) {
                    viewModel.stopAdhanPreview()
                } else {
                    viewModel.previewOrStopAdhan(voice)
                }
            },
            onImportFromDevice = {
                pendingImportType = cfg.type
                runCatching {
                    importAudioLauncher.launch(arrayOf("audio/*"))
                }.onFailure {
                    pendingImportType = null
                    viewModel.showBannerMessage(
                        L10n.pick(lang, "لا يتوفر متصفح ملفات صوتية على هذا الجهاز", "No audio picker available on this device")
                    )
                }
                editingSoundFor = null
            },
            onStopAll = {
                viewModel.stopActiveAdhanAlarm()
            },
            onDismiss = {
                viewModel.stopAdhanPreview()
                editingSoundFor = null
            }
        )
    }
}

@Composable
private fun ReminderTimePickerDialog(
    config: SpiritualReminderConfig,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    var hour by remember(config) { mutableIntStateOf(config.hour) }
    var minute by remember(config) { mutableIntStateOf(config.minute) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = L10n.pick(lang, "ضبط وقت التذكير", "Set Reminder Time", "Eslatma vaqtini belgilash"),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = L10n.pick(lang, config.titleAr, config.titleEn, config.titleUz),
                    style = MaterialTheme.typography.bodySmall,
                    color = noorColors.goldAccent
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TimeNumberStepper(
                        label = L10n.pick(lang, "الساعة", "Hour", "Soat"),
                        value = hour,
                        onIncrement = { hour = (hour + 1) % 24 },
                        onDecrement = { hour = (hour + 23) % 24 }
                    )
                    Text(
                        text = ":",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = noorColors.goldAccent
                    )
                    TimeNumberStepper(
                        label = L10n.pick(lang, "الدقيقة", "Minute", "Daqiqa"),
                        value = minute,
                        onIncrement = { minute = (minute + 5) % 60 },
                        onDecrement = { minute = (minute + 55) % 60 }
                    )
                }

                Text(
                    text = L10n.pick(lang, "أوقات مقترحة", "Quick Presets", "Tezkor vaqtlar"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    config.presets.forEach { (ph, pm) ->
                        LiquidGlassChip(
                            label = String.format(Locale.US, "%02d:%02d", ph, pm),
                            selected = hour == ph && minute == pm,
                            onClick = {
                                hour = ph
                                minute = pm
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(hour, minute) },
                modifier = Modifier.testTag("reminder_time_save_button")
            ) {
                Text(L10n.pick(lang, "حفظ", "Save", "Saqlash"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(L10n.pick(lang, "إلغاء", "Cancel", "Bekor qilish"))
            }
        }
    )
}

@Composable
private fun TimeNumberStepper(
    label: String,
    value: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    val noorColors = LocalNoorColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        IconButton(
            onClick = onIncrement,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(EmeraldPrimary.copy(alpha = 0.2f))
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Increase $label", tint = noorColors.goldAccent)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = String.format(Locale.US, "%02d", value),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(modifier = Modifier.height(6.dp))
        IconButton(
            onClick = onDecrement,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(EmeraldPrimary.copy(alpha = 0.2f))
        ) {
            Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label", tint = noorColors.goldAccent)
        }
    }
}

@Composable
private fun ReminderSoundPickerDialog(
    config: SpiritualReminderConfig,
    allVoices: List<AdhanVoiceOption>,
    selectedVoiceId: String,
    previewingVoiceId: String?,
    onSelectVoice: (AdhanVoiceOption) -> Unit,
    onPreviewVoice: (AdhanVoiceOption) -> Unit,
    onImportFromDevice: () -> Unit,
    onStopAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = L10n.pick(lang, "اختر صوت التذكير", "Choose Reminder Sound", "Eslatma ovozini tanlash"),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = L10n.pick(lang, config.titleAr, config.titleEn, config.titleUz),
                    style = MaterialTheme.typography.bodySmall,
                    color = noorColors.goldAccent
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Zero-permission SAF import audio file button
                Button(
                    onClick = onImportFromDevice,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("reminder_import_audio_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        L10n.pick(
                            lang,
                            "استيراد صوت من جهازي (MP3 / M4A / WAV)",
                            "Import Audio from Device",
                            "Qurilmadan audio fayl tanlash"
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 310.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(allVoices, key = { it.id }) { voice ->
                        val isSelected = voice.id == selectedVoiceId
                        val isPlaying = previewingVoiceId == voice.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isSelected) EmeraldBright.copy(alpha = 0.22f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                )
                                .border(
                                    width = if (isSelected) 1.2.dp else 0.8.dp,
                                    color = if (isSelected) GoldPrimary else noorColors.glassBorderBottom,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable { onSelectVoice(voice) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isSelected) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = noorColors.goldAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = L10n.pick(lang, voice.nameAr, voice.nameEn),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = L10n.pick(lang, voice.muezzinAr, voice.muezzinEn),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onPreviewVoice(voice) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Stop" else "Preview",
                                    tint = noorColors.goldAccent
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(L10n.pick(lang, "إغلاق", "Close", "Yopish"))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onStopAll) {
                Text(L10n.pick(lang, "إيقاف الصوت", "Stop Sound", "Ovozni to'xtatish"))
            }
        }
    )
}

fun formatReminderTime(hour: Int, minute: Int, lang: AppLanguage): String {
    val safeH = hour.coerceIn(0, 23)
    val safeM = minute.coerceIn(0, 59)
    val isAm = safeH < 12
    val h12 = when {
        safeH == 0 -> 12
        safeH > 12 -> safeH - 12
        else -> safeH
    }
    return when (lang) {
        AppLanguage.ARABIC -> String.format(Locale.US, "%02d:%02d %s", h12, safeM, if (isAm) "ص" else "م")
        AppLanguage.UZBEK, AppLanguage.RUSSIAN -> String.format(Locale.US, "%02d:%02d", safeH, safeM)
        AppLanguage.ENGLISH -> String.format(Locale.US, "%02d:%02d %s", h12, safeM, if (isAm) "AM" else "PM")
    }
}
