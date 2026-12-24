package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.KeyEvent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.AdhanLockScreenActivity
import com.example.audio.AdhanSilenceControls
import com.example.audio.NoorAdhanVolumeMonitor
import com.example.domain.model.AppLanguage
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.SemanticSuccess
import com.example.ui.i18n.L10n
import kotlinx.coroutines.delay
import java.util.Locale

private data class OemGuidance(
    val brandTitleAr: String,
    val brandTitleEn: String,
    val tipAr: String,
    val tipEn: String
)

private fun resolveOemGuidance(): OemGuidance {
    val maker = Build.MANUFACTURER.orEmpty().lowercase(Locale.ROOT)
    val brand = Build.BRAND.orEmpty().lowercase(Locale.ROOT)
    val combined = "$maker $brand"
    return when {
        combined.contains("samsung") -> OemGuidance(
            brandTitleAr = "إرشاد أجهزة سامسونج (One UI)",
            brandTitleEn = "Samsung (One UI) Tip",
            tipAr = "اجعل البطارية للتطبيق «غير مقيد»، وتأكد من إيقاف وضعه في «التطبيقات في وضع النوم العميق» حتى لا تتأخر الأذانات أو أزرار الصوت.",
            tipEn = "Set Battery to Unrestricted and keep NOOR out of Deep Sleeping Apps so Adhan and volume-button silencing always respond immediately."
        )
        combined.contains("xiaomi") || combined.contains("redmi") || combined.contains("poco") -> OemGuidance(
            brandTitleAr = "إرشاد أجهزة شاومي / ريدمي / بوكو",
            brandTitleEn = "Xiaomi / Redmi / POCO Tip",
            tipAr = "فعّل «التشغيل التلقائي»، واضبط موفر البطارية على «بلا قيود»، واقفل التطبيق في شاشة التطبيقات الأخيرة لثبات إيقاف الأذان بالصوت.",
            tipEn = "Enable Autostart, set Battery Saver to No Restrictions, and lock NOOR in Recents for rock-solid background Adhan and volume stop."
        )
        combined.contains("oppo") || combined.contains("realme") || combined.contains("oneplus") -> OemGuidance(
            brandTitleAr = "إرشاد أجهزة أوبو / ريلمي / ون بلس",
            brandTitleEn = "Oppo / Realme / OnePlus Tip",
            tipAr = "اسمح بـ«النشاط في الخلفية» و«التشغيل التلقائي» من إعدادات البطارية للتطبيق لضمان عمل الأذان وأزرار الصوت والشاشة مغلقة.",
            tipEn = "Allow Background Activity and Auto-launch in Battery settings so Adhan and volume keys stay active with the screen off."
        )
        combined.contains("huawei") || combined.contains("honor") -> OemGuidance(
            brandTitleAr = "إرشاد أجهزة هواوي / هونر",
            brandTitleEn = "Huawei / Honor Tip",
            tipAr = "افتح «تشغيل التطبيق» واختر «إدارة يدوية» مع تفعيل التشغيل التلقائي والتشغيل الثانوي والعمل في الخلفية.",
            tipEn = "Open App Launch, choose Manage Manually, and turn on Auto-launch, Secondary launch, and Run in background."
        )
        combined.contains("vivo") || combined.contains("iqoo") -> OemGuidance(
            brandTitleAr = "إرشاد أجهزة فيفو / iQOO",
            brandTitleEn = "Vivo / iQOO Tip",
            tipAr = "فعّل «الاستهلاك العالي للبطارية في الخلفية» و«التشغيل التلقائي» للتطبيق لضمان استجابة الأذان وأزرار الصوت فوراً.",
            tipEn = "Enable High Background Power Consumption and Autostart so Adhan and hardware volume stop trigger instantly."
        )
        else -> OemGuidance(
            brandTitleAr = "إرشاد سريع لأجهزة أندرويد",
            brandTitleEn = "Android Background Tip",
            tipAr = "اضبط البطارية على «غير مقيد» واسمح بالإشعارات والظهور فوق شاشة القفل لضمان أفضل استجابة لإيقاف الأذان من أزرار الصوت.",
            tipEn = "Set Battery to Unrestricted and allow notifications plus full-screen lock-screen display for the best volume-button silence response."
        )
    }
}

@Composable
fun AdhanVolumeSilenceCard(
    lang: AppLanguage,
    onTestWithSound: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val noorColors = LocalNoorColors.current

    var flipEnabled by remember { mutableStateOf(AdhanSilenceControls.isFlipToSilenceEnabled(context)) }
    var screenOffEnabled by remember { mutableStateOf(AdhanSilenceControls.isScreenOffSilenceEnabled(context)) }
    var callSilenceEnabled by remember { mutableStateOf(AdhanSilenceControls.isCallAutoSilenceEnabled(context)) }
    var showVolumeTestDialog by remember { mutableStateOf(false) }

    val oem = remember { resolveOemGuidance() }

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("adhan_volume_controls_card"),
        goldBorder = false
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.VolumeOff,
                contentDescription = null,
                tint = noorColors.goldAccent
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = L10n.pick(
                    lang,
                    "إسكات الأذان الذكي وأدوات الحماية",
                    "Smart Adhan Silence & Protection"
                ),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = noorColors.goldAccent
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = L10n.pick(
                lang,
                "أزرار الصوت تُسكت الأذان دائماً على كل الأجهزة حتى والشاشة مغلقة، مع إيقاف القرآن تلقائياً عند دخول وقت الصلاة.",
                "Volume buttons always silence Adhan across devices even when locked, and Quran playback pauses automatically during Adhan."
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(10.dp))

        SilenceOptionRow(
            icon = Icons.Rounded.ScreenRotation,
            title = L10n.pick(lang, "قلب الهاتف لأسفل لإسكات الأذان", "Flip Phone Face-Down to Silence"),
            subtitle = L10n.pick(lang, "اقلب الهاتف على وجهه بهدوء لإيقاف الصوت فوراً", "Turn the phone face-down gently to silence"),
            checked = flipEnabled,
            testTag = "flip_to_silence_switch",
            onCheckedChange = {
                flipEnabled = it
                AdhanSilenceControls.setFlipToSilenceEnabled(context, it)
            }
        )

        SilenceOptionRow(
            icon = Icons.Rounded.PowerSettingsNew,
            title = L10n.pick(lang, "زر التشغيل / إطفاء الشاشة لإسكات الأذان", "Power Button / Screen-Off Silence"),
            subtitle = L10n.pick(lang, "إيقاف الأذان عند قفل الشاشة أثناء التفاعل", "Stops Adhan when you turn off the screen"),
            checked = screenOffEnabled,
            testTag = "screen_off_silence_switch",
            onCheckedChange = {
                screenOffEnabled = it
                AdhanSilenceControls.setScreenOffSilenceEnabled(context, it)
            }
        )

        SilenceOptionRow(
            icon = Icons.Rounded.PhoneInTalk,
            title = L10n.pick(lang, "إيقاف تلقائي عند المكالمات الهاتفية", "Auto-Silence on Incoming Calls"),
            subtitle = L10n.pick(lang, "بدون أي إذن إضافي — يستجيب للرنين والمكالمات", "Zero extra permissions — detects ringing & calls"),
            checked = callSilenceEnabled,
            testTag = "call_auto_silence_switch",
            onCheckedChange = {
                callSilenceEnabled = it
                AdhanSilenceControls.setCallAutoSilenceEnabled(context, it)
            }
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { showVolumeTestDialog = true },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("interactive_volume_test_button"),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.VolumeOff, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(L10n.pick(lang, "اختبار زر الصوت", "Test Volume Key"), maxLines = 1)
            }
            OutlinedButton(
                onClick = onTestWithSound,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("test_volume_with_adhan_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(L10n.pick(lang, "مع صوت", "With Sound"), maxLines = 1)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        Spacer(modifier = Modifier.height(10.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.PhoneAndroid,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = L10n.pick(lang, oem.brandTitleAr, oem.brandTitleEn),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = L10n.pick(lang, oem.tipAr, oem.tipEn),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = { openAppDetailsSettings(context) },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("oem_app_settings_button"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(L10n.pick(lang, "فتح إعدادات التطبيق والبطارية", "Open App & Battery Settings"), maxLines = 1)
        }
    }

    if (showVolumeTestDialog) {
        InteractiveVolumeKeyTestDialog(
            lang = lang,
            onDismiss = { showVolumeTestDialog = false }
        )
    }
}

@Composable
private fun SilenceOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun InteractiveVolumeKeyTestDialog(
    lang: AppLanguage,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var detectedKeyLabel by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val hadActiveAdhan = com.example.audio.AdhanPlaybackService.isAnyAdhanActive(context)
        if (!hadActiveAdhan) {
            NoorAdhanVolumeMonitor.arm(context) {
                if (detectedKeyLabel == null) {
                    detectedKeyLabel = L10n.pick(
                        lang,
                        "تم التقاط زر الصوت بنجاح عبر مراقب النظام ✓",
                        "Volume button detected via system monitor ✓"
                    )
                }
            }
        }
        onDispose {
            if (!hadActiveAdhan && !com.example.audio.AdhanPlaybackService.isAnyAdhanActive(context)) {
                NoorAdhanVolumeMonitor.disarm()
            }
        }
    }

    LaunchedEffect(detectedKeyLabel) {
        if (detectedKeyLabel != null) {
            delay(2_200L)
            onDismiss()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.onPreviewKeyEvent { keyEvent ->
            val native = keyEvent.nativeKeyEvent
            if (native.action == KeyEvent.ACTION_DOWN &&
                native.repeatCount == 0 &&
                AdhanLockScreenActivity.isStopKeyCode(native.keyCode)
            ) {
                detectedKeyLabel = when (native.keyCode) {
                    KeyEvent.KEYCODE_VOLUME_UP -> L10n.pick(lang, "ممتاز! تم التقاط زر رفع الصوت فوراً ✓", "Great! Volume Up detected instantly ✓")
                    KeyEvent.KEYCODE_VOLUME_DOWN -> L10n.pick(lang, "ممتاز! تم التقاط زر خفض الصوت فوراً ✓", "Great! Volume Down detected instantly ✓")
                    else -> L10n.pick(lang, "ممتاز! تم التقاط زر كتم/إيقاف الصوت فوراً ✓", "Great! Silence key detected instantly ✓")
                }
                true
            } else {
                false
            }
        },
        icon = {
            Icon(
                imageVector = if (detectedKeyLabel != null) Icons.Rounded.CheckCircle else Icons.Rounded.VolumeOff,
                contentDescription = null,
                tint = if (detectedKeyLabel != null) SemanticSuccess else MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = if (detectedKeyLabel != null) {
                    L10n.pick(lang, "نجح الاختبار!", "Test Passed!")
                } else {
                    L10n.pick(lang, "اختبار زر الصوت لإيقاف الأذان", "Volume-Button Stop Test")
                }
            )
        },
        text = {
            Text(
                text = detectedKeyLabel ?: L10n.pick(
                    lang,
                    "اضغط الآن على زر رفع الصوت أو خفض الصوت في هاتفك للتأكد من استجابة إيقاف الأذان فوراً.",
                    "Press Volume Up or Volume Down on your phone now to verify instant Adhan silencing."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = if (detectedKeyLabel != null) SemanticSuccess else MaterialTheme.colorScheme.onSurface
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(L10n.pick(lang, "إغلاق", "Close"))
            }
        }
    )
}

private fun openAppDetailsSettings(context: Context) {
    runCatching {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        context.startActivity(intent)
    }
}
