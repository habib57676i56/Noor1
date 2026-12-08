package com.example.security

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class BiometricCapability {
    READY,
    DEVICE_CREDENTIAL_ONLY,
    UNAVAILABLE
}

data class BiometricLockSettings(
    val requireBiometricAdmin: Boolean = false,
    val requireBiometricNotes: Boolean = false
)

/**
 * Hardware Biometric & Device Credential Lock Manager backed by AES-256-GCM NoorEncryptedPrefs.
 * Works directly on ComponentActivity without requiring FragmentActivity or extra dependencies.
 */
object NoorBiometricLockManager {

    private const val PREF_FILE = "noor_biometric_lock_prefs"
    private const val KEY_REQUIRE_ADMIN = "require_biometric_admin"
    private const val KEY_REQUIRE_NOTES = "require_biometric_notes"

    private val _state = MutableStateFlow(BiometricLockSettings())
    val state: StateFlow<BiometricLockSettings> = _state.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context): BiometricLockSettings {
        if (loaded) return _state.value
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        val snap = BiometricLockSettings(
            requireBiometricAdmin = prefs.getBoolean(KEY_REQUIRE_ADMIN, false),
            requireBiometricNotes = prefs.getBoolean(KEY_REQUIRE_NOTES, false)
        )
        _state.value = snap
        loaded = true
        return snap
    }

    fun setRequireBiometricAdmin(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        NoorEncryptedPrefs.open(context, PREF_FILE).putBoolean(KEY_REQUIRE_ADMIN, enabled)
        _state.value = _state.value.copy(requireBiometricAdmin = enabled)
    }

    fun setRequireBiometricNotes(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        NoorEncryptedPrefs.open(context, PREF_FILE).putBoolean(KEY_REQUIRE_NOTES, enabled)
        _state.value = _state.value.copy(requireBiometricNotes = enabled)
    }

    fun checkCapability(context: Context): BiometricCapability {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bm = runCatching { context.getSystemService(BiometricManager::class.java) }.getOrNull()
            if (bm != null) {
                val res = runCatching {
                    bm.canAuthenticate(
                        BiometricManager.Authenticators.BIOMETRIC_STRONG or
                            BiometricManager.Authenticators.BIOMETRIC_WEAK
                    )
                }.getOrDefault(BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE)
                if (res == BiometricManager.BIOMETRIC_SUCCESS) return BiometricCapability.READY
                val credRes = runCatching {
                    bm.canAuthenticate(BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                }.getOrDefault(BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED)
                if (credRes == BiometricManager.BIOMETRIC_SUCCESS) {
                    return BiometricCapability.DEVICE_CREDENTIAL_ONLY
                }
            }
        } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
            val bm = runCatching { context.getSystemService(BiometricManager::class.java) }.getOrNull()
            val res = runCatching { bm?.canAuthenticate() }.getOrNull()
            if (res == BiometricManager.BIOMETRIC_SUCCESS) return BiometricCapability.READY
        }

        val km = runCatching { context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager }.getOrNull()
        return if (km?.isDeviceSecure == true) {
            BiometricCapability.DEVICE_CREDENTIAL_ONLY
        } else {
            BiometricCapability.UNAVAILABLE
        }
    }

    @Suppress("DEPRECATION")
    fun authenticate(
        context: Context,
        title: String,
        subtitle: String,
        cancelLabel: String,
        onLegacyCredentialIntent: ((Intent) -> Unit)? = null,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val activity = context.findActivity()
        if (activity == null) {
            onError("Activity unavailable")
            return
        }
        val cap = checkCapability(context)
        if (cap == BiometricCapability.UNAVAILABLE) {
            onError("No biometric or device PIN lock configured on this device")
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val prompt = BiometricPrompt.Builder(activity)
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setAllowedAuthenticators(
                        BiometricManager.Authenticators.BIOMETRIC_STRONG or
                            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                            BiometricManager.Authenticators.DEVICE_CREDENTIAL
                    )
                    .build()
                prompt.authenticate(
                    CancellationSignal(),
                    activity.mainExecutor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                            onSuccess()
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                            if (errorCode != BiometricPrompt.BIOMETRIC_ERROR_CANCELED &&
                                errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED
                            ) {
                                onError(errString?.toString().orEmpty())
                            }
                        }
                    }
                )
            }.onFailure { err ->
                onError(err.localizedMessage ?: "Biometric prompt unavailable")
            }
            return
        }

        if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
            runCatching {
                val prompt = BiometricPrompt.Builder(activity)
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setDeviceCredentialAllowed(true)
                    .build()
                prompt.authenticate(
                    CancellationSignal(),
                    activity.mainExecutor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                            onSuccess()
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                            if (errorCode != BiometricPrompt.BIOMETRIC_ERROR_CANCELED &&
                                errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED
                            ) {
                                onError(errString?.toString().orEmpty())
                            }
                        }
                    }
                )
            }.onFailure { err ->
                onError(err.localizedMessage ?: "Biometric prompt unavailable")
            }
            return
        }

        // API 24-28 KeyguardManager Confirm Device Credential fallback
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val intent = km?.createConfirmDeviceCredentialIntent(title, subtitle)
        if (intent != null && onLegacyCredentialIntent != null) {
            onLegacyCredentialIntent(intent)
        } else {
            onError(cancelLabel)
        }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
