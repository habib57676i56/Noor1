package com.example.security

import android.content.Context
import android.content.SharedPreferences

/**
 * Drop-in AES-256-GCM Encrypted SharedPreferences wrapper backed by [NoorCryptoVault].
 *
 * Replaces deprecated Jetpack `security-crypto` with direct hardware-backed AndroidKeyStore
 * AES-256-GCM + context-bound AAD encryption for sensitive preference values while transparently
 * migrating any legacy plaintext keys from earlier app versions.
 */
class NoorEncryptedPrefs private constructor(
    private val delegate: SharedPreferences,
    private val prefsNamespace: String
) {
    fun getString(key: String, defaultValue: String? = null): String? {
        val raw = delegate.getString(key, null) ?: return defaultValue
        val aad = "sp:$prefsNamespace:$key"
        return if (NoorCryptoVault.isEncryptedValue(raw)) {
            NoorCryptoVault.decryptStringStrict(raw, aad) ?: defaultValue
        } else {
            // Transparently read legacy plaintext and lazily re-encrypt at rest
            putString(key, raw)
            raw
        }
    }

    fun putString(key: String, value: String?) {
        val editor = delegate.edit()
        if (value == null) {
            editor.remove(key)
        } else {
            val aad = "sp:$prefsNamespace:$key"
            editor.putString(key, NoorCryptoVault.encryptString(value, aad))
        }
        editor.apply()
    }

    fun getInt(key: String, defaultValue: Int): Int {
        val encKey = "__enc_i_$key"
        val encRaw = delegate.getString(encKey, null)
        if (encRaw != null) {
            val dec = NoorCryptoVault.decryptStringStrict(encRaw, "sp:$prefsNamespace:$key")
            val parsed = dec?.toIntOrNull()
            if (parsed != null) return parsed
        }
        if (delegate.contains(key)) {
            val legacy = runCatching { delegate.getInt(key, defaultValue) }.getOrDefault(defaultValue)
            putInt(key, legacy)
            return legacy
        }
        return defaultValue
    }

    fun putInt(key: String, value: Int) {
        val encKey = "__enc_i_$key"
        val encrypted = NoorCryptoVault.encryptString(value.toString(), "sp:$prefsNamespace:$key")
        delegate.edit()
            .putString(encKey, encrypted)
            .remove(key)
            .apply()
    }

    fun getLong(key: String, defaultValue: Long): Long {
        val encKey = "__enc_l_$key"
        val encRaw = delegate.getString(encKey, null)
        if (encRaw != null) {
            val dec = NoorCryptoVault.decryptStringStrict(encRaw, "sp:$prefsNamespace:$key")
            val parsed = dec?.toLongOrNull()
            if (parsed != null) return parsed
        }
        if (delegate.contains(key)) {
            val legacy = runCatching { delegate.getLong(key, defaultValue) }.getOrDefault(defaultValue)
            putLong(key, legacy)
            return legacy
        }
        return defaultValue
    }

    fun putLong(key: String, value: Long) {
        val encKey = "__enc_l_$key"
        val encrypted = NoorCryptoVault.encryptString(value.toString(), "sp:$prefsNamespace:$key")
        delegate.edit()
            .putString(encKey, encrypted)
            .remove(key)
            .apply()
    }

    fun getBoolean(key: String, defaultValue: Boolean): Boolean {
        val encKey = "__enc_b_$key"
        val encRaw = delegate.getString(encKey, null)
        if (encRaw != null) {
            val dec = NoorCryptoVault.decryptStringStrict(encRaw, "sp:$prefsNamespace:$key")
            if (dec == "true") return true
            if (dec == "false") return false
        }
        if (delegate.contains(key)) {
            val legacy = runCatching { delegate.getBoolean(key, defaultValue) }.getOrDefault(defaultValue)
            putBoolean(key, legacy)
            return legacy
        }
        return defaultValue
    }

    fun putBoolean(key: String, value: Boolean) {
        val encKey = "__enc_b_$key"
        val encrypted = NoorCryptoVault.encryptString(value.toString(), "sp:$prefsNamespace:$key")
        delegate.edit()
            .putString(encKey, encrypted)
            .remove(key)
            .apply()
    }

    fun getFloat(key: String, defaultValue: Float): Float {
        val encKey = "__enc_f_$key"
        val encRaw = delegate.getString(encKey, null)
        if (encRaw != null) {
            val dec = NoorCryptoVault.decryptStringStrict(encRaw, "sp:$prefsNamespace:$key")
            val parsed = dec?.toFloatOrNull()
            if (parsed != null) return parsed
        }
        if (delegate.contains(key)) {
            val legacy = runCatching { delegate.getFloat(key, defaultValue) }.getOrDefault(defaultValue)
            putFloat(key, legacy)
            return legacy
        }
        return defaultValue
    }

    fun putFloat(key: String, value: Float) {
        val encKey = "__enc_f_$key"
        val encrypted = NoorCryptoVault.encryptString(value.toString(), "sp:$prefsNamespace:$key")
        delegate.edit()
            .putString(encKey, encrypted)
            .remove(key)
            .apply()
    }

    fun getStringSet(key: String, defaultValue: Set<String> = emptySet()): Set<String> {
        val encKey = "__enc_ss_$key"
        val encRaw = delegate.getString(encKey, null)
        if (encRaw != null) {
            val dec = NoorCryptoVault.decryptStringStrict(encRaw, "sp:$prefsNamespace:$key")
            if (dec != null) {
                return runCatching {
                    val arr = org.json.JSONArray(dec)
                    buildSet {
                        for (i in 0 until arr.length()) {
                            add(arr.optString(i, ""))
                        }
                    }.filter { it.isNotEmpty() }.toSet()
                }.getOrDefault(defaultValue)
            }
        }
        if (delegate.contains(key)) {
            val legacy = runCatching { delegate.getStringSet(key, defaultValue) }.getOrNull() ?: defaultValue
            putStringSet(key, legacy)
            return legacy
        }
        return defaultValue
    }

    fun putStringSet(key: String, value: Set<String>?) {
        val encKey = "__enc_ss_$key"
        val editor = delegate.edit().remove(key)
        if (value == null) {
            editor.remove(encKey)
        } else {
            val arr = org.json.JSONArray()
            value.forEach { arr.put(it) }
            val encrypted = NoorCryptoVault.encryptString(arr.toString(), "sp:$prefsNamespace:$key")
            editor.putString(encKey, encrypted)
        }
        editor.apply()
    }

    fun remove(key: String) {
        delegate.edit()
            .remove(key)
            .remove("__enc_i_$key")
            .remove("__enc_l_$key")
            .remove("__enc_b_$key")
            .remove("__enc_f_$key")
            .remove("__enc_ss_$key")
            .apply()
    }

    fun clear() {
        delegate.edit().clear().apply()
    }

    companion object {
        fun open(context: Context, name: String): NoorEncryptedPrefs {
            val sp = context.applicationContext.getSharedPreferences(name, Context.MODE_PRIVATE)
            return NoorEncryptedPrefs(sp, name)
        }
    }
}
