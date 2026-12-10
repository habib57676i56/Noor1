package com.example.ui.components

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.security.BiometricCapability
import com.example.security.NoorBiometricLockManager
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.SemanticError
import com.example.ui.theme.SemanticSuccess

/**
 * Reusable Liquid Glass Emerald-Gold Dual Lock Screen supporting:
 * - In-app numeric PIN (4-6 digits, salted PBKDF2-SHA256)
 * - Hardware Fingerprint / Face / Device Credential Biometrics
 * - Simultaneous availability or Dual-Factor mode (requires BOTH Biometric + PIN together)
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
    val lockSettings by NoorBiometricLockManager.state.collectAsStateWithLifecycle()
    val capability = remember(context) { NoorBiometricLockManager.checkCapability(context) }

    val hasPin = lockSettings.hasCustomPin
    val pinLength = lockSettings.pinLength.coerceIn(4, 6)
    val biometricEnabled = lockSettings.biometricWithPinEnabled && capability != BiometricCapability.UNAVAILABLE
    val requireDual = hasPin && biometricEnabled && lockSettings.requireDualPinAndBiometric

    var enteredPin by remember { mutableStateOf("") }
    var pinVerified by remember { mutableStateOf(false) }
    var biometricVerified by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var lockoutRemainingSec by remember { mutableStateOf(0) }

    LaunchedEffect(context) {
        NoorBiometricLockManager.ensureLoaded(context)
    }

    LaunchedEffect(lockSettings.pinLockoutUntilMs) {
        while (true) {
            val rem = ((lockSettings.pinLockoutUntilMs - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
            lockoutRemainingSec = rem
            if (rem <= 0) break
            kotlinx.coroutines.delay(1000L)
        }
    }

    BackHandler(enabled = true) {
        onCancel?.invoke()
    }

    fun evaluateCompletion(pinOk: Boolean, bioOk: Boolean) {
        if (requireDual) {
            if (pinOk && bioOk) {
                onUnlocked()
            }
        } else {
            if (pinOk || bioOk) {
                onUnlocked()
            }
        }
    }

    val legacyCredLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            errorMsg = null
            biometricVerified = true
            NoorBiometricLockManager.resetPinLockout(context)
            evaluateCompletion(pinOk = pinVerified, bioOk = true)
        } else {
            errorMsg = L10n.pick(
                lang,
                "لم يكتمل التحقق بالبصمة أو قفل الجهاز",
                "Biometric or device credential verification cancelled"
            )
        }
    }

    fun triggerBiometricUnlock() {
        errorMsg = null
        if (capability == BiometricCapability.UNAVAILABLE) {
            errorMsg = L10n.pick(
                lang,
                "لم يتم تفعيل البصمة أو قفل الشاشة في إعدادات النظام. استخدم رمز PIN.",
                "No system biometric or screen lock found. Please use your PIN."
            )
            return
        }
        NoorBiometricLockManager.authenticate(
            context = context,
            title = L10n.pick(lang, sectionTitleAr, sectionTitleEn),
            subtitle = L10n.pick(
                lang,
                "التحقق بالبصمة أو الوجه للمتابعة",
                "Verify with fingerprint or face to continue"
            ),
            cancelLabel = L10n.pick(lang, "إلغاء", "Cancel"),
            onLegacyCredentialIntent = { legacyCredLauncher.launch(it) },
            onSuccess = {
                errorMsg = null
                biometricVerified = true
                NoorBiometricLockManager.resetPinLockout(context)
                evaluateCompletion(pinOk = pinVerified, bioOk = true)
            },
            onError = { msg ->
                if (msg.isNotBlank()) errorMsg = msg
            }
        )
    }

    fun handleDigitTap(digit: Int) {
        if (!hasPin || pinVerified || lockoutRemainingSec > 0) return
        if (enteredPin.length >= pinLength) return
        errorMsg = null
        val next = enteredPin + digit.toString()
        enteredPin = next
        if (next.length == pinLength) {
            if (NoorBiometricLockManager.verifyCustomPin(context, next)) {
                pinVerified = true
                if (requireDual && !biometricVerified) {
                    triggerBiometricUnlock()
                } else {
                    evaluateCompletion(pinOk = true, bioOk = biometricVerified)
                }
            } else {
                enteredPin = ""
                val newRem = NoorBiometricLockManager.remainingPinLockoutSeconds(context)
                errorMsg = if (newRem > 0) {
                    L10n.pick(
                        lang,
                        "تم تجاوز المحاولات المسموحة — انتظر $newRem ثانية أو افتح بالبصمة",
                        "Too many failed attempts — wait ${newRem}s or unlock with biometrics"
                    )
                } else {
                    L10n.pick(
                        lang,
                        "رمز PIN غير صحيح، حاول مرة أخرى",
                        "Incorrect PIN code, please try again"
                    )
                }
            }
        }
    }

    LaunchedEffect(autoPromptOnMount, biometricEnabled) {
        if (autoPromptOnMount && biometricEnabled && !biometricVerified) {
            triggerBiometricUnlock()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        noorColors.bgTop,
                        noorColors.bgMid,
                        noorColors.bgBottom
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .testTag("noor_biometric_gate_overlay"),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassCard(
            strong = true,
            goldBorder = true,
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(GoldBright.copy(alpha = 0.24f), GoldPrimary.copy(alpha = 0.08f))
                            )
                        )
                        .border(1.5.dp, GoldBright.copy(alpha = 0.72f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            hasPin && !biometricEnabled -> Icons.Rounded.Pin
                            capability == BiometricCapability.READY -> Icons.Rounded.Fingerprint
                            else -> Icons.Rounded.Lock
                        },
                        contentDescription = null,
                        tint = noorColors.goldAccent,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Text(
                    text = L10n.pick(
                        lang,
                        if (hasPin && biometricEnabled) "مقفول برمز PIN والبصمة" else if (hasPin) "مقفول برمز PIN" else "مقفول بالبصمة",
                        if (hasPin && biometricEnabled) "Locked with PIN & Biometrics" else if (hasPin) "Locked with PIN" else "Biometric Lock"
                    ),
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

                if (requireDual) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VerificationStepBadge(
                            label = L10n.pick(lang, "البصمة", "Biometric"),
                            verified = biometricVerified
                        )
                        VerificationStepBadge(
                            label = L10n.pick(lang, "رمز PIN", "PIN Code"),
                            verified = pinVerified
                        )
                    }
                    Text(
                        text = when {
                            !biometricVerified && !pinVerified -> L10n.pick(
                                lang,
                                "التحقق المزدوج مُفعّل: أكمل البصمة وأدخل رمز PIN معاً للفتح",
                                "Dual Lock active: complete both Biometric & PIN to unlock"
                            )
                            biometricVerified && !pinVerified -> L10n.pick(
                                lang,
                                "تم تأكيد البصمة ✓ — أدخل رمز PIN لإكمال الفتح",
                                "Biometric verified ✓ — Enter your PIN to unlock"
                            )
                            else -> L10n.pick(
                                lang,
                                "تم تأكيد رمز PIN ✓ — امسح البصمة لإكمال الفتح",
                                "PIN verified ✓ — Scan Biometrics to unlock"
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticSuccess,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Text(
                        text = L10n.pick(
                            lang,
                            if (hasPin && biometricEnabled) {
                                "أدخل رمز PIN المكون من $pinLength أرقام أو استخدم البصمة للفتح."
                            } else if (hasPin) {
                                "أدخل رمز PIN المكون من $pinLength أرقام للمتابعة."
                            } else {
                                "تحقق بهويتك عبر البصمة أو الوجه أو قفل الجهاز للمتابعة."
                            },
                            if (hasPin && biometricEnabled) {
                                "Enter your $pinLength-digit PIN or use Biometrics to unlock."
                            } else if (hasPin) {
                                "Enter your $pinLength-digit PIN to continue."
                            } else {
                                "Verify your identity via fingerprint, face, or device PIN."
                            }
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = SemanticError,
                        textAlign = TextAlign.Center
                    )
                }

                if (hasPin) {
                    Spacer(Modifier.height(2.dp))
                    // PIN Dots Indicator
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.testTag("pin_dots_row")
                        ) {
                            repeat(pinLength) { idx ->
                                val filled = pinVerified || idx < enteredPin.length
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                pinVerified -> SemanticSuccess
                                                filled -> GoldBright
                                                else -> Color.White.copy(alpha = 0.14f)
                                            }
                                        )
                                        .border(
                                            width = 1.4.dp,
                                            color = if (filled) GoldPrimary else GoldPrimary.copy(alpha = 0.45f),
                                            shape = CircleShape
                                        )
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        // Sleek 3x4 Glass Numeric Keypad (always LTR digit order 1-2-3 / 4-5-6 / 7-8-9 / Bio-0-Back)
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val rows = listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9))
                            rows.forEach { rowDigits ->
                                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    rowDigits.forEach { digit ->
                                        PinKeypadDigitButton(
                                            digit = digit,
                                            enabled = !pinVerified,
                                            onClick = { handleDigitTap(digit) }
                                        )
                                    }
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Left slot: Biometric shortcut button (if supported) or Clear
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .border(1.dp, GoldPrimary.copy(alpha = 0.35f), CircleShape)
                                        .clickable(role = Role.Button) {
                                            if (biometricEnabled) {
                                                triggerBiometricUnlock()
                                            } else {
                                                enteredPin = ""
                                                errorMsg = null
                                            }
                                        }
                                        .testTag("pin_keypad_biometric_shortcut"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (biometricEnabled) Icons.Rounded.Fingerprint else Icons.Rounded.Clear,
                                        contentDescription = L10n.pick(lang, "البصمة", "Biometric"),
                                        tint = if (biometricVerified) SemanticSuccess else noorColors.goldAccent,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }

                                PinKeypadDigitButton(
                                    digit = 0,
                                    enabled = !pinVerified,
                                    onClick = { handleDigitTap(0) }
                                )

                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .border(1.dp, GoldPrimary.copy(alpha = 0.28f), CircleShape)
                                        .clickable(role = Role.Button, enabled = enteredPin.isNotEmpty() && !pinVerified) {
                                            enteredPin = enteredPin.dropLast(1)
                                            errorMsg = null
                                        }
                                        .testTag("pin_keypad_backspace"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                        contentDescription = L10n.pick(lang, "مسح", "Backspace"),
                                        tint = Color.White.copy(alpha = if (enteredPin.isNotEmpty()) 0.9f else 0.35f),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (biometricEnabled) {
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = { triggerBiometricUnlock() },
                        enabled = !biometricVerified,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("biometric_unlock_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (biometricVerified) SemanticSuccess else GoldPrimary,
                            contentColor = EmeraldDeep
                        )
                    ) {
                        Icon(
                            if (biometricVerified) Icons.Rounded.CheckCircle else Icons.Rounded.Fingerprint,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (biometricVerified) {
                                L10n.pick(lang, "تم تأكيد البصمة ✓", "Biometric Verified ✓")
                            } else {
                                L10n.pick(lang, "فتح بالبصمة", "Unlock with Biometrics")
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (onCancel != null) {
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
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

@Composable
private fun VerificationStepBadge(
    label: String,
    verified: Boolean
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (verified) SemanticSuccess.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.08f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (verified) SemanticSuccess else GoldPrimary.copy(alpha = 0.35f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (verified) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                contentDescription = null,
                tint = if (verified) SemanticSuccess else GoldBright,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (verified) SemanticSuccess else Color.White
            )
        }
    }
}

@Composable
private fun PinKeypadDigitButton(
    digit: Int,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (enabled) 0.14f else 0.05f),
                        Color.White.copy(alpha = if (enabled) 0.06f else 0.02f)
                    )
                )
            )
            .border(
                width = 1.dp,
                color = GoldPrimary.copy(alpha = if (enabled) 0.45f else 0.18f),
                shape = CircleShape
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .testTag("pin_key_$digit"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = digit.toString(),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = if (enabled) Color.White else Color.White.copy(alpha = 0.35f)
        )
    }
}
