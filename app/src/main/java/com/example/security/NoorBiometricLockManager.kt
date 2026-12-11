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
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class BiometricCapability {
    READY,
    DEVICE_CREDENTIAL_ONLY,
    UNAVAILABLE
}

data class BiometricLockSettings(
    val requireAppLock: Boolean = false,
    val requireBiometricAdmin: Boolean = false,
    val requireBiometricNotes: Boolean = false,
    val hasCustomPin: Boolean = false,
    val pinLength: Int = 4,
    val biometricWithPinEnabled: Boolean = true,
    val requireDualPinAndBiometric: Boolean = false,
    val autoLockTimeoutSec: Int = 0, // 0 = immediate on background, 60 = 1m, 300 = 5m, -1 = launch only
    val hideScreenInRecents: Boolean = false,
    val failedPinAttempts: Int = 0,
    val pinLockoutUntilMs: Long = 0L,
    val wipeOnExtremeBruteForce: Boolean = false
)

/**
 * Hardware Biometric, Device Credential & Custom Salted-PBKDF2 PIN Lock Manager
 * backed by AES-256-GCM NoorEncryptedPrefs.
 * Works directly on ComponentActivity without requiring FragmentActivity or extra dependencies.
 */
object NoorBiometricLockManager {

    private const val PREF_FILE = "noor_biometric_lock_prefs"
    private const val KEY_REQUIRE_APP = "require_app_lock"
    private const val KEY_REQUIRE_ADMIN = "require_biometric_admin"
    private const val KEY_REQUIRE_NOTES = "require_biometric_notes"
    private const val KEY_PIN_SALT = "custom_pin_salt_hex"
    private const val KEY_PIN_HASH = "custom_pin_hash_hex"
    private const val KEY_PIN_LEN = "custom_pin_length"
    private const val KEY_BIOMETRIC_WITH_PIN = "biometric_with_pin_enabled"
    private const val KEY_DUAL_PIN_AND_BIOMETRIC = "require_dual_pin_and_biometric"
    private const val KEY_AUTO_LOCK_TIMEOUT_SEC = "auto_lock_timeout_sec"
    private const val KEY_HIDE_SCREEN_RECENTS = "hide_screen_in_recents"
    private const val KEY_FAILED_PIN_ATTEMPTS = "failed_pin_attempts"
    private const val KEY_PIN_LOCKOUT_UNTIL_MS = "pin_lockout_until_ms"
    private const val KEY_LAST_BG_TIMESTAMP_MS = "last_bg_timestamp_ms"
    private const val KEY_WIPE_ON_BRUTE_FORCE = "wipe_on_brute_force"

    private const val PBKDF2_ITERATIONS = 10_000
    const val MAX_FREE_PIN_ATTEMPTS = 5
    const val MAX_WIPE_PIN_ATTEMPTS = 8

    private val _state = MutableStateFlow(BiometricLockSettings())
    val state: StateFlow<BiometricLockSettings> = _state.asStateFlow()

    private val _isManualLockRequested = MutableStateFlow(false)
    val isManualLockRequested: StateFlow<Boolean> = _isManualLockRequested.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context): BiometricLockSettings {
        if (loaded) return _state.value
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        val storedHash = prefs.getString(KEY_PIN_HASH, "").orEmpty()
        val storedSalt = prefs.getString(KEY_PIN_SALT, "").orEmpty()
        val hasPin = storedHash.isNotBlank() && storedSalt.isNotBlank()
        val pinLen = prefs.getInt(KEY_PIN_LEN, 4).coerceIn(4, 6)
        val bioWithPin = prefs.getBoolean(KEY_BIOMETRIC_WITH_PIN, true)
        val dualMode = hasPin && prefs.getBoolean(KEY_DUAL_PIN_AND_BIOMETRIC, false)
        val timeoutSec = prefs.getInt(KEY_AUTO_LOCK_TIMEOUT_SEC, 0)
        val hideRecents = prefs.getBoolean(KEY_HIDE_SCREEN_RECENTS, false)
        val failedAttempts = prefs.getInt(KEY_FAILED_PIN_ATTEMPTS, 0).coerceAtLeast(0)
        val lockoutUntil = prefs.getString(KEY_PIN_LOCKOUT_UNTIL_MS, "0")?.toLongOrNull() ?: 0L
        val wipeOnBrute = prefs.getBoolean(KEY_WIPE_ON_BRUTE_FORCE, false)

        val snap = BiometricLockSettings(
            requireAppLock = prefs.getBoolean(KEY_REQUIRE_APP, false),
            requireBiometricAdmin = prefs.getBoolean(KEY_REQUIRE_ADMIN, false),
            requireBiometricNotes = prefs.getBoolean(KEY_REQUIRE_NOTES, false),
            hasCustomPin = hasPin,
            pinLength = pinLen,
            biometricWithPinEnabled = bioWithPin,
            requireDualPinAndBiometric = dualMode,
            autoLockTimeoutSec = timeoutSec,
            hideScreenInRecents = hideRecents,
            failedPinAttempts = failedAttempts,
            pinLockoutUntilMs = lockoutUntil,
            wipeOnExtremeBruteForce = wipeOnBrute
        )
        _state.value = snap
        loaded = true
        return snap
    }

    fun requestImmediateAppLock() {
        _isManualLockRequested.value = true
    }

    fun clearManualLockRequest() {
        _isManualLockRequested.value = false
    }

    fun setRequireAppLock(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        prefs.putBoolean(KEY_REQUIRE_APP, enabled)
        if (!enabled) {
            prefs.putString(KEY_LAST_BG_TIMESTAMP_MS, "0")
        }
        _state.value = _state.value.copy(requireAppLock = enabled)
    }

    fun setAutoLockTimeoutSec(context: Context, timeoutSec: Int) {
        ensureLoaded(context)
        val sanitized = when (timeoutSec) {
            -1, 0, 60, 300, 900 -> timeoutSec
            else -> timeoutSec.coerceAtLeast(0)
        }
        NoorEncryptedPrefs.open(context, PREF_FILE).putInt(KEY_AUTO_LOCK_TIMEOUT_SEC, sanitized)
        _state.value = _state.value.copy(autoLockTimeoutSec = sanitized)
    }

    fun setHideScreenInRecents(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        NoorEncryptedPrefs.open(context, PREF_FILE).putBoolean(KEY_HIDE_SCREEN_RECENTS, enabled)
        _state.value = _state.value.copy(hideScreenInRecents = enabled)
    }

    fun setWipeOnExtremeBruteForce(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        NoorEncryptedPrefs.open(context, PREF_FILE).putBoolean(KEY_WIPE_ON_BRUTE_FORCE, enabled)
        _state.value = _state.value.copy(wipeOnExtremeBruteForce = enabled)
    }

    fun recordAppBackgrounded(context: Context, nowMs: Long = System.currentTimeMillis()) {
        val current = ensureLoaded(context)
        if (!current.requireAppLock) return
        NoorEncryptedPrefs.open(context, PREF_FILE).putString(KEY_LAST_BG_TIMESTAMP_MS, nowMs.toString())
    }

    fun shouldRelockOnResume(context: Context, nowMs: Long = System.currentTimeMillis()): Boolean {
        val current = ensureLoaded(context)
        if (!current.requireAppLock) return false
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        val bgAt = prefs.getString(KEY_LAST_BG_TIMESTAMP_MS, "0")?.toLongOrNull() ?: 0L
        prefs.putString(KEY_LAST_BG_TIMESTAMP_MS, "0")
        if (current.autoLockTimeoutSec < 0 || bgAt <= 0L) return false
        val elapsedMs = (nowMs - bgAt).coerceAtLeast(0L)
        return elapsedMs >= current.autoLockTimeoutSec.toLong() * 1000L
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

    fun setBiometricWithPinEnabled(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        prefs.putBoolean(KEY_BIOMETRIC_WITH_PIN, enabled)
        val nextDual = if (!enabled) false else _state.value.requireDualPinAndBiometric
        if (!enabled && _state.value.requireDualPinAndBiometric) {
            prefs.putBoolean(KEY_DUAL_PIN_AND_BIOMETRIC, false)
        }
        _state.value = _state.value.copy(
            biometricWithPinEnabled = enabled,
            requireDualPinAndBiometric = nextDual
        )
    }

    fun setRequireDualPinAndBiometric(context: Context, enabled: Boolean) {
        ensureLoaded(context)
        val canEnable = enabled && _state.value.hasCustomPin && _state.value.biometricWithPinEnabled
        NoorEncryptedPrefs.open(context, PREF_FILE).putBoolean(KEY_DUAL_PIN_AND_BIOMETRIC, canEnable)
        _state.value = _state.value.copy(requireDualPinAndBiometric = canEnable)
    }

    fun isValidPinFormat(pin: String): Boolean =
        pin.length in 4..6 && pin.all { it.isDigit() }

    fun setCustomPin(context: Context, pin: String): Boolean {
        if (!isValidPinFormat(pin)) return false
        ensureLoaded(context)
        val salt = ByteArray(16).apply { SecureRandom().nextBytes(this) }
        val hash = derivePinHash(pin, salt)
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        prefs.putString(KEY_PIN_SALT, salt.toHexString())
        prefs.putString(KEY_PIN_HASH, hash.toHexString())
        prefs.putInt(KEY_PIN_LEN, pin.length)
        prefs.putInt(KEY_FAILED_PIN_ATTEMPTS, 0)
        prefs.putString(KEY_PIN_LOCKOUT_UNTIL_MS, "0")
        _state.value = _state.value.copy(
            hasCustomPin = true,
            pinLength = pin.length,
            failedPinAttempts = 0,
            pinLockoutUntilMs = 0L
        )
        return true
    }

    fun clearCustomPin(context: Context) {
        ensureLoaded(context)
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        prefs.remove(KEY_PIN_SALT)
        prefs.remove(KEY_PIN_HASH)
        prefs.remove(KEY_PIN_LEN)
        prefs.putBoolean(KEY_DUAL_PIN_AND_BIOMETRIC, false)
        prefs.putInt(KEY_FAILED_PIN_ATTEMPTS, 0)
        prefs.putString(KEY_PIN_LOCKOUT_UNTIL_MS, "0")
        _state.value = _state.value.copy(
            hasCustomPin = false,
            pinLength = 4,
            requireDualPinAndBiometric = false,
            failedPinAttempts = 0,
            pinLockoutUntilMs = 0L
        )
    }

    fun remainingPinLockoutSeconds(context: Context, nowMs: Long = System.currentTimeMillis()): Int {
        val current = ensureLoaded(context)
        val remainingMs = current.pinLockoutUntilMs - nowMs
        return if (remainingMs > 0L) ((remainingMs + 999L) / 1000L).toInt() else 0
    }

    fun resetPinLockout(context: Context) {
        ensureLoaded(context)
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        prefs.putInt(KEY_FAILED_PIN_ATTEMPTS, 0)
        prefs.putString(KEY_PIN_LOCKOUT_UNTIL_MS, "0")
        _state.value = _state.value.copy(failedPinAttempts = 0, pinLockoutUntilMs = 0L)
    }

    fun verifyCustomPin(context: Context, candidatePin: String): Boolean =
        verifyCustomPinAt(context, candidatePin, System.currentTimeMillis())

    internal fun verifyCustomPinAt(
        context: Context,
        candidatePin: String,
        nowMs: Long
    ): Boolean {
        val current = ensureLoaded(context)
        if (current.pinLockoutUntilMs > nowMs) return false
        if (!isValidPinFormat(candidatePin)) return false
        if (!current.hasCustomPin) return false
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        val saltHex = prefs.getString(KEY_PIN_SALT, "").orEmpty()
        val hashHex = prefs.getString(KEY_PIN_HASH, "").orEmpty()
        if (saltHex.isBlank() || hashHex.isBlank()) return false
        val salt = saltHex.hexToByteArray() ?: return false
        val expected = hashHex.hexToByteArray() ?: return false
        val actual = derivePinHash(candidatePin, salt)
        val ok = MessageDigest.isEqual(expected, actual)
        if (ok) {
            if (current.failedPinAttempts > 0 || current.pinLockoutUntilMs > 0L) {
                resetPinLockout(context)
            }
        } else {
            val nextAttempts = current.failedPinAttempts + 1
            if (current.wipeOnExtremeBruteForce && nextAttempts >= MAX_WIPE_PIN_ATTEMPTS) {
                runCatching { NoorSecurityGuard.shredEphemeralCaches(context) }
                runCatching { NoorEncryptedPrefs.open(context, "noor_private_notes").clear() }
                runCatching { NoorEncryptedPrefs.open(context, "noor_fasting_companion").clear() }
                runCatching { NoorEncryptedPrefs.open(context, "noor_private_duas_vault").clear() }
                runCatching { NoorEncryptedPrefs.open(context, "noor_sacred_pulse").clear() }
                runCatching { NoorEncryptedPrefs.open(context, "noor_mushaf_hifz_vault").clear() }
            }
            val cooldownSec = when {
                nextAttempts >= MAX_FREE_PIN_ATTEMPTS + 2 -> 120L
                nextAttempts >= MAX_FREE_PIN_ATTEMPTS + 1 -> 60L
                nextAttempts >= MAX_FREE_PIN_ATTEMPTS -> 30L
                else -> 0L
            }
            val nextUntil = if (cooldownSec > 0L) nowMs + cooldownSec * 1000L else 0L
            prefs.putInt(KEY_FAILED_PIN_ATTEMPTS, nextAttempts)
            prefs.putString(KEY_PIN_LOCKOUT_UNTIL_MS, nextUntil.toString())
            _state.value = _state.value.copy(
                failedPinAttempts = nextAttempts,
                pinLockoutUntilMs = nextUntil
            )
        }
        return ok
    }

    private fun derivePinHash(pin: String, salt: ByteArray): ByteArray {
        return try {
            val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
            try {
                SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            } finally {
                spec.clearPassword()
            }
        } catch (_: Exception) {
            val md = MessageDigest.getInstance("SHA-256")
            md.update(salt)
            md.update(pin.toByteArray(Charsets.UTF_8))
            md.digest()
        }
    }

    private fun ByteArray.toHexString(): String =
        joinToString("") { "%02x".format(it) }

    private fun String.hexToByteArray(): ByteArray? {
        if (length % 2 != 0 || isEmpty()) return null
        return runCatching {
            ByteArray(length / 2) { idx ->
                substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
            }
        }.getOrNull()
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
