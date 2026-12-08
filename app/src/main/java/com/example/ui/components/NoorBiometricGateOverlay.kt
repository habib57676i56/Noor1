package com.example.ui.components

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.security.BiometricCapability
import com.example.security.NoorBiometricLockManager
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.SemanticError

/**
 * Reusable Liquid Glass Emerald-Gold Biometric Gate Overlay for Super Admin & Personal Notes.
 */
@Composable
fun NoorBiometricGateOverlay(
    sectionTitleAr: String,
    sectionTitleEn: String,
    onUnlocked: () -> Unit,
    onCancel: (() -> Unit)? = null,
    autoPromptOnMount: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    val capability = remember(context) { NoorBiometricLockManager.checkCapability(context) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val legacyCredLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            errorMsg = null
            onUnlocked()
        } else {
            errorMsg = L10n.pick(
                lang,
                "لم يكتمل التحقق من قفل الجهاز",
                "Device credential verification cancelled"
            )
        }
    }

    fun triggerUnlock() {
        errorMsg = null
        if (capability == BiometricCapability.UNAVAILABLE) {
            errorMsg = L10n.pick(
                lang,
                "لم يتم إعداد بصمة أو رمز PIN لقفل الهاتف في إعدادات النظام. يُرجى تفعيل قفل الشاشة أولاً.",
                "No biometric or device PIN is set up in system settings. Please enable a device screen lock first."
            )
            return
        }
        NoorBiometricLockManager.authenticate(
            context = context,
            title = L10n.pick(lang, sectionTitleAr, sectionTitleEn),
            subtitle = L10n.pick(
                lang,
                "التحقق بالبصمة أو الوجه أو قفل الجهاز للمتابعة",
                "Verify with fingerprint, face, or device PIN to continue"
            ),
            cancelLabel = L10n.pick(lang, "إلغاء", "Cancel"),
            onLegacyCredentialIntent = { legacyCredLauncher.launch(it) },
            onSuccess = {
                errorMsg = null
                onUnlocked()
            },
            onError = { msg ->
                if (msg.isNotBlank()) errorMsg = msg
            }
        )
    }

    LaunchedEffect(autoPromptOnMount) {
        if (autoPromptOnMount && capability != BiometricCapability.UNAVAILABLE) {
            triggerUnlock()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xF0031510),
                        Color(0xF505221B),
                        Color(0xF8020E0B)
                    )
                )
            )
            .padding(24.dp)
            .testTag("noor_biometric_gate_overlay"),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassCard(
            strong = true,
            goldBorder = true,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(GoldBright.copy(alpha = 0.25f), GoldPrimary.copy(alpha = 0.08f))
                            )
                        )
                        .border(1.5.dp, GoldBright.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (capability == BiometricCapability.READY) Icons.Rounded.Fingerprint else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = noorColors.goldAccent,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Text(
                    text = L10n.pick(lang, "مقفول للخصوصية", "Locked for Privacy"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = noorColors.goldAccent,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = L10n.pick(lang, sectionTitleAr, sectionTitleEn),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = L10n.pick(
                        lang,
                        "تحقق بهويتك عبر البصمة أو الوجه أو رمز قفل الجهاز للوصول إلى هذا القسم المحمي.",
                        "Verify your identity using fingerprint, face, or device PIN to access this protected section."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = SemanticError,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick = { triggerUnlock() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("biometric_unlock_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldPrimary,
                        contentColor = EmeraldDeep
                    )
                ) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = L10n.pick(lang, "فتح بالبصمة", "Unlock with Biometrics"),
                        fontWeight = FontWeight.Bold
                    )
                }

                if (onCancel != null) {
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("biometric_cancel_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(L10n.pick(lang, "رجوع", "Back"))
                    }
                }
            }
        }
    }
}
