package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import com.example.ui.components.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.cloud.AuthResult
import com.example.data.cloud.FirebaseAuthHelper
import com.example.data.cloud.GlobalAppConfigDoc
import com.example.ui.components.IslamicGeometricBackground
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import kotlinx.coroutines.launch

/**
 * Google Sign-In Gate via Jetpack Credential Manager (GetSignInWithGoogleOption).
 * Automatically attempts silent returning-user sign-in once, then offers explicit Sign-In button.
 */
@Composable
fun NoorAuthGateScreen(
    onSignedIn: () -> Unit = {},
    onContinueOfflineWhenUnconfigured: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lang = LocalAppLanguage.current
    val isFirebaseConfigured = remember(context) { FirebaseAuthHelper.isFirebaseConfigured(context) }

    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isFirebaseConfigured) {
        if (!isFirebaseConfigured) return@LaunchedEffect
        isSigningIn = true
        when (FirebaseAuthHelper.attemptSilentAutoSignIn(context)) {
            is AuthResult.Success -> onSignedIn()
            else -> Unit
        }
        isSigningIn = false
    }

    IslamicGeometricBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .testTag("auth_gate_screen"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xEE0B251B), Color(0xF505120D))))
                    .border(1.2.dp, GoldPrimary.copy(alpha = 0.6f), RoundedCornerShape(30.dp))
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(EmeraldPrimary, EmeraldDeep)))
                        .border(2.dp, GoldBright, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Mosque, contentDescription = null, tint = GoldBright, modifier = Modifier.size(40.dp))
                }

                Text(
                    text = L10n.pick(lang, "نور — NOOR 3.0", "NOOR 3.0"),
                    fontFamily = AmiriFontFamily,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldBright
                )

                Text(
                    text = L10n.pick(
                        lang,
                        "الرفيق الإسلامي المتكامل — أذكار موثّقة، قرآن كريم، مواقيت صلاة ومزامنة سحابية آمنة",
                        "The Complete Islamic Companion — Authentic Adhkar, Holy Quran, Prayer Times & Secure Cloud Sync"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )

                if (!isFirebaseConfigured) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(GoldPrimary.copy(alpha = 0.14f))
                            .border(1.dp, GoldPrimary.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Text(
                            text = L10n.pick(
                                lang,
                                "تم بناء نسخة الـ APK هذه بدون ملف إعدادات Firebase (google-services.json). يمكنك متابعة استخدام القرآن والأذكار ومواقيت الصلاة محلياً الآن، أو بناء الـ APK مباشرة من AI Studio لتفعيل تسجيل الدخول عبر Google والمزامنة السحابية.",
                                "This APK was built without Firebase config (google-services.json). You can use Quran, Adhkar, and Prayer Times offline now, or build the APK directly from AI Studio to enable Google Sign-In & cloud sync."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = GoldBright,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFFCA5A5),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                if (isFirebaseConfigured) {
                    Button(
                        onClick = {
                            if (isSigningIn) return@Button
                            errorMessage = null
                            scope.launch {
                                isSigningIn = true
                                when (val res = FirebaseAuthHelper.signInWithGoogleInteractive(context)) {
                                    is AuthResult.Success -> onSignedIn()
                                    is AuthResult.Cancelled -> {
                                        val detailSuffix = res.detail?.takeIf { it.isNotBlank() }?.let { "\n($it)" }.orEmpty()
                                        errorMessage = L10n.pick(
                                            lang,
                                            "لم يكتمل تسجيل الدخول عبر Google (تم الإلغاء أو تعذّر التحقق من شهادة التطبيق/الإنترنت). يمكنك المحاولة مجدداً أو المتابعة بالوضع المحلي بالأسفل.$detailSuffix",
                                            "Google Sign-In did not complete (cancelled or rejected by Play Services/network). Try again or continue in Offline Mode below.$detailSuffix",
                                            "Google orqali kirish yakunlanmadi. Qayta urinib ko‘ring yoki oflayn rejimda davom eting.$detailSuffix",
                                            "Вход через Google не завершён. Попробуйте снова или продолжите в офлайн-режиме ниже.$detailSuffix"
                                        )
                                    }
                                    is AuthResult.NoCredential -> {
                                        val detailSuffix = res.detail?.takeIf { it.isNotBlank() }?.let { "\n($it)" }.orEmpty()
                                        errorMessage = L10n.pick(
                                            lang,
                                            "تعذّر إتمام الدخول عبر Google: تأكد من إضافة حساب Google على الجهاز وتوفّر خدمات Google Play (وإن كنت تستخدم نسخة Release من GitHub فتأكد من إضافة بصمة SHA-1 في Firebase Console). يمكنك أيضاً المتابعة بالوضع المحلي بالأسفل.$detailSuffix",
                                            "Could not sign in with Google: verify a Google account is added on this device and Play Services is reachable (for GitHub Release APKs, ensure its SHA-1 fingerprint is registered in Firebase Console). You can also continue in Offline Mode below.$detailSuffix",
                                            "Google orqali kirib bo‘lmadi: qurilmada Google hisobi borligini va Play Services ishlashini tekshiring. Quyidagi oflayn rejimda ham davom etishingiz mumkin.$detailSuffix",
                                            "Не удалось войти через Google: проверьте аккаунт Google и доступность Google Play Services. Вы также можете продолжить в офлайн-режиме ниже.$detailSuffix"
                                        )
                                    }
                                    is AuthResult.Error -> {
                                        val lower = res.message.lowercase()
                                        val isShaOrConfig = lower.contains("28444") ||
                                            lower.contains("developer") ||
                                            lower.contains("sha") ||
                                            lower.contains("certificate") ||
                                            lower.contains("calling package") ||
                                            lower.contains("cannot find a matching credential") ||
                                            lower.contains("16:")
                                        errorMessage = if (isShaOrConfig) {
                                            L10n.pick(
                                                lang,
                                                "تم رفض تسجيل الدخول لأن بصمة توقيع هذه النسخة (SHA-1) غير مسجّلة في Firebase Console، أو أن خدمات Google محجوبة على الشبكة. أضف بصمة SHA-1 في إعدادات مشروع Firebase أو استخدم الوضع المحلي بالأسفل.\n(${res.message})",
                                                "Google Sign-In was rejected because this APK's signing SHA-1 fingerprint is not registered in Firebase Console yet, or Google Play Services is blocked. Register the Release SHA-1 in Firebase Console or use Offline Mode below.\n(${res.message})",
                                                "Kirish rad etildi: ushbu APK SHA-1 imzosi Firebase Console'da ro‘yxatdan o‘tmagan. Firebase'ga SHA-1 qo‘shing yoki pastdagi oflayn rejimdan foydalaning.\n(${res.message})",
                                                "Вход отклонён: SHA-1 отпечаток этой сборки не зарегистрирован в Firebase Console или сервисы Google недоступны. Добавьте SHA-1 в Firebase или используйте офлайн-режим ниже.\n(${res.message})"
                                            )
                                        } else {
                                            res.message
                                        }
                                    }
                                }
                                isSigningIn = false
                            }
                        },
                        enabled = !isSigningIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("google_sign_in_button"),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldPrimary,
                            contentColor = EmeraldDeep
                        )
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = EmeraldDeep, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Login, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = L10n.pick(lang, "تسجيل الدخول عبر Google", "Sign in with Google"),
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }

                    Text(
                        text = L10n.pick(
                            lang,
                            "تسجيل دخول آمن وموثّق عبر Google لحماية بياناتك ومزامنة عباداتك",
                            "Verified Google Sign-In protects your profile, support tickets, and cloud sync"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center
                    )

                    if (onContinueOfflineWhenUnconfigured != null) {
                        OutlinedButton(
                            onClick = onContinueOfflineWhenUnconfigured,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("offline_local_mode_button"),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = GoldBright)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = L10n.pick(lang, "المتابعة بدون إنترنت (وضع نور المحلي)", "Continue Offline (Local NOOR Mode)"),
                                fontWeight = FontWeight.Bold,
                                color = GoldBright
                            )
                        }
                    }
                } else if (onContinueOfflineWhenUnconfigured != null) {
                    Button(
                        onClick = onContinueOfflineWhenUnconfigured,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("offline_local_mode_button"),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldPrimary,
                            contentColor = EmeraldDeep
                        )
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = L10n.pick(lang, "الدخول للوضع المحلي (بدون إنترنت)", "Continue in Offline Mode"),
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
            }
        }
    }
}

/**
 * Live Maintenance Mode Gate reflected immediately from GlobalAppConfigDoc.
 * Verified Super Admin / Owner can bypass maintenance mode to enter Admin Control Center.
 */
@Composable
fun MaintenanceModeScreen(
    config: GlobalAppConfigDoc,
    canBypassAsAdmin: Boolean,
    onOpenAdminCenter: () -> Unit
) {
    // Non-dismissible gate: back press cannot bypass global Maintenance Mode.
    BackHandler(enabled = true) {}
    val lang = LocalAppLanguage.current
    IslamicGeometricBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .testTag("maintenance_mode_screen"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xF0081B14))
                    .border(1.2.dp, GoldPrimary.copy(alpha = 0.6f), RoundedCornerShape(28.dp))
                    .padding(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(Icons.Rounded.Build, contentDescription = null, tint = GoldBright, modifier = Modifier.size(52.dp))
                Text(
                    text = L10n.pick(lang, "صيانة مجدولة — نور", "Scheduled Maintenance — NOOR"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = L10n.pick(lang, config.maintenanceMessageAr, config.maintenanceMessageEn),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )
                if (canBypassAsAdmin) {
                    OutlinedButton(
                        onClick = onOpenAdminCenter,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = GoldBright)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = L10n.pick(lang, "دخول لوحة تحكم المالك", "Enter Super Admin Control Center"),
                            color = GoldBright,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
