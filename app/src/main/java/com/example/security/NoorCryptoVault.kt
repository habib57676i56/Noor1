package com.example.security

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Hardware-backed Cryptographic Vault for NOOR (AES-256-GCM + AndroidKeyStore/StrongBox + HMAC-SHA256).
 *
 * Security design:
 * 1. Primary Key: Hardware-backed AES-256-GCM key inside AndroidKeyStore (requests StrongBox on API 28+,
 *    gracefully falls back to TEE Keystore if StrongBox is absent on device).
 * 2. Integrity Key: AndroidKeyStore HmacSHA256 key for tamper-evident seals on critical payloads.
 * 3. Authenticated Encryption: Every record uses a fresh 96-bit IV, 128-bit GCM authentication tag,
 *    and context-bound Associated Authenticated Data (AAD) so ciphertexts cannot be transplanted
 *    between tables, keys, or backup contexts.
 * 4. Portable Encrypted Backups (NOOR_ENC_BACKUP_V2): PBKDF2WithHmacSHA256 (120,000 iterations,
 *    16-byte random salt) -> AES-256-GCM with random 12-byte IV & AAD.
 * 5. Device-Sealed Backups (NOOR_VAULT_BACKUP_V1): Keystore AES-256-GCM + HMAC-SHA256 seal.
 * 6. Binary File Encryption (ENCF1): Per-file AES-256-GCM encryption for private local recordings.
 * 7. Zero data loss on upgrade: `decryptStringOrPlaintext` transparently reads pre-v4.2.30 plaintext
 *    while strictly verifying and rejecting any tampered `"ENCv1:"` ciphertext.
 */
object NoorCryptoVault {

    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val MASTER_KEY_ALIAS = "noor_vault_aes256_master_v1"
    private const val HMAC_KEY_ALIAS = "noor_vault_hmac256_seal_v1"

    private const val CIPHER_PREFIX = "ENCv1:"
    private const val FILE_MAGIC = "ENCF1"
    private const val AES_GCM_TRANSFORM = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val IV_BYTES = 12
    private const val SALT_BYTES = 16
    private const val BACKUP_PBKDF2_ITERATIONS = 120_000
    private const val KEY_BITS = 256

    const val BACKUP_ENVELOPE_PASSWORD_V2 = "NOOR_ENC_BACKUP_V2"
    const val BACKUP_ENVELOPE_VAULT_V1 = "NOOR_VAULT_BACKUP_V1"

    private val secureRandom = SecureRandom()
    private val keyLock = Any()

    // Fallback in-process keys used ONLY when AndroidKeyStore is absent (JVM / Robolectric unit tests)
    @Volatile
    private var jvmTestAesKey: SecretKey? = null

    @Volatile
    private var jvmTestHmacKey: SecretKey? = null

    private fun isRobolectricOrJvmWithoutKeystore(): Boolean {
        if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) return true
        return runCatching {
            KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            false
        }.getOrDefault(true)
    }

    fun isHardwareKeystoreActive(): Boolean = !isRobolectricOrJvmWithoutKeystore()

    private fun getOrCreateMasterAesKey(): SecretKey {
        if (isRobolectricOrJvmWithoutKeystore()) {
            return jvmTestAesKey ?: synchronized(keyLock) {
                jvmTestAesKey ?: run {
                    // Ephemeral process-local 256-bit key in Robolectric JVM tests (never persisted hardcoded)
                    val kg = KeyGenerator.getInstance("AES")
                    kg.init(KEY_BITS, secureRandom)
                    kg.generateKey().also { jvmTestAesKey = it }
                }
            }
        }
        synchronized(keyLock) {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            (ks.getKey(MASTER_KEY_ALIAS, null) as? SecretKey)?.let { return it }

            fun generate(useStrongBox: Boolean): SecretKey {
                val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
                val builder = KeyGenParameterSpec.Builder(
                    MASTER_KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(KEY_BITS)
                    .setRandomizedEncryptionRequired(true)

                if (useStrongBox && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    builder.setIsStrongBoxBacked(true)
                }
                keyGen.init(builder.build())
                return keyGen.generateKey()
            }

            return try {
                generate(useStrongBox = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P)
            } catch (_: Throwable) {
                generate(useStrongBox = false)
            }
        }
    }

    private fun getOrCreateHmacKey(): SecretKey {
        if (isRobolectricOrJvmWithoutKeystore()) {
            return jvmTestHmacKey ?: synchronized(keyLock) {
                jvmTestHmacKey ?: run {
                    val kg = KeyGenerator.getInstance("HmacSHA256")
                    kg.init(256, secureRandom)
                    kg.generateKey().also { jvmTestHmacKey = it }
                }
            }
        }
        synchronized(keyLock) {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            (ks.getKey(HMAC_KEY_ALIAS, null) as? SecretKey)?.let { return it }

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                HMAC_KEY_ALIAS,
                KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
            )
                .setKeySize(256)
                .build()
            keyGen.init(spec)
            return keyGen.generateKey()
        }
    }

    fun isEncryptedValue(value: String?): Boolean =
        !value.isNullOrEmpty() && value.startsWith(CIPHER_PREFIX)

    /**
     * Encrypts UTF-8 plaintext using AES-256-GCM with context-bound AAD.
     * Note: Empty strings stay empty to preserve UI empty-state checks without bloating storage.
     */
    fun encryptString(plaintext: String, aad: String = "noor_default"): String {
        if (plaintext.isEmpty()) return ""
        if (plaintext.startsWith(CIPHER_PREFIX)) return plaintext
        val key = getOrCreateMasterAesKey()
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORM)
        if (isRobolectricOrJvmWithoutKeystore()) {
            val iv = ByteArray(IV_BYTES).also { secureRandom.nextBytes(it) }
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        } else {
            // AndroidKeyStore with randomizedEncryptionRequired=true generates a hardware CSPRNG IV
            cipher.init(Cipher.ENCRYPT_MODE, key)
        }
        cipher.updateAAD(aad.toByteArray(Charsets.UTF_8))
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val iv = cipher.iv
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val ctB64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
        return "$CIPHER_PREFIX$ivB64:$ctB64"
    }

    /**
     * Strictly decrypts an `"ENCv1:..."` value. Returns null if malformed, tampered, or AAD mismatches.
     */
    fun decryptStringStrict(encrypted: String, aad: String = "noor_default"): String? {
        if (!encrypted.startsWith(CIPHER_PREFIX)) return null
        val payload = encrypted.removePrefix(CIPHER_PREFIX)
        val sepIdx = payload.indexOf(':')
        if (sepIdx <= 0 || sepIdx >= payload.length - 1) return null
        return try {
            val iv = Base64.decode(payload.substring(0, sepIdx), Base64.NO_WRAP)
            val ciphertext = Base64.decode(payload.substring(sepIdx + 1), Base64.NO_WRAP)
            val key = getOrCreateMasterAesKey()
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORM)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(aad.toByteArray(Charsets.UTF_8))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Backward-compatible read:
     * - If stored value is `"ENCv1:..."`: decrypts strictly; if tampered/unreadable returns fallback.
     * - If stored value is legacy plaintext: returns it transparently.
     */
    fun decryptStringOrPlaintext(
        stored: String,
        aad: String = "noor_default",
        onTamperFallback: String = ""
    ): String {
        if (stored.isEmpty()) return ""
        if (!stored.startsWith(CIPHER_PREFIX)) return stored
        return decryptStringStrict(stored, aad) ?: onTamperFallback
    }

    /**
     * Computes a Keystore-bound HMAC-SHA256 hex digest for tamper detection.
     */
    fun computeIntegritySeal(data: String, contextTag: String = "noor_seal"): String {
        val key = getOrCreateHmacKey()
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(key)
        mac.update(contextTag.toByteArray(Charsets.UTF_8))
        mac.update(':'.code.toByte())
        val raw = mac.doFinal(data.toByteArray(Charsets.UTF_8))
        return bytesToHex(raw)
    }

    fun verifyIntegritySeal(data: String, expectedHex: String, contextTag: String = "noor_seal"): Boolean {
        if (expectedHex.isBlank()) return false
        val actual = computeIntegritySeal(data, contextTag)
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.UTF_8),
            expectedHex.trim().lowercase().toByteArray(Charsets.UTF_8)
        )
    }

    /**
     * Derives a domain-separated subkey using RFC-5869 HKDF-Expand (HMAC-SHA256)
     * anchored on the device's AndroidKeyStore/StrongBox HMAC-SHA256 root key.
     * Ensures cryptographic isolation between independent NOOR subsystems (audit chain, caches, sessions).
     */
    fun deriveSubkeyBytes(domainInfo: String, lengthBytes: Int = 32): ByteArray {
        require(lengthBytes in 16..64) { "Derived subkey length must be 16..64 bytes" }
        val prk = getOrCreateHmacKey()
        val infoBytes = domainInfo.toByteArray(Charsets.UTF_8)
        val out = ByteArray(lengthBytes)
        var offset = 0
        var prevT = ByteArray(0)
        var counter = 1
        while (offset < lengthBytes) {
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(prk)
            if (prevT.isNotEmpty()) mac.update(prevT)
            mac.update(infoBytes)
            mac.update(counter.toByte())
            prevT = mac.doFinal()
            val copyLen = minOf(prevT.size, lengthBytes - offset)
            System.arraycopy(prevT, 0, out, offset, copyLen)
            offset += copyLen
            counter++
        }
        prevT.fill(0)
        return out
    }

    /**
     * Computes a domain-isolated HMAC-SHA256 hex digest using a derived HKDF subkey.
     */
    fun computeDomainHmac(domain: String, data: String): String {
        val subkey = deriveSubkeyBytes(domainInfo = "noor:hkdf:v1:$domain", lengthBytes = 32)
        return try {
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(SecretKeySpec(subkey, "HmacSHA256"))
            bytesToHex(mac.doFinal(data.toByteArray(Charsets.UTF_8)))
        } finally {
            subkey.fill(0)
        }
    }

    fun verifyDomainHmac(domain: String, data: String, expectedHex: String): Boolean {
        if (expectedHex.isBlank()) return false
        val actual = computeDomainHmac(domain, data)
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.UTF_8),
            expectedHex.trim().lowercase().toByteArray(Charsets.UTF_8)
        )
    }

    data class ChainedAuditLink(
        val entryId: String,
        val actorUid: String,
        val action: String,
        val category: String,
        val details: String,
        val timestampMillis: Long,
        val prevHashHex: String,
        val hashHex: String
    )

    /**
     * Computes a sequential tamper-evident HMAC-SHA256 chain link for audit logs.
     * Modifying, deleting, or reordering any historic record invalidates all subsequent links.
     */
    fun computeChainedAuditHash(
        prevHashHex: String,
        entryId: String,
        actorUid: String,
        action: String,
        category: String,
        details: String,
        timestampMillis: Long
    ): String {
        val canonical = buildString {
            append(prevHashHex).append('|')
            append(entryId).append('|')
            append(actorUid).append('|')
            append(action).append('|')
            append(category).append('|')
            append(details).append('|')
            append(timestampMillis)
        }
        return computeDomainHmac("audit_chain_v1", canonical)
    }

    fun verifyAuditChain(
        links: List<ChainedAuditLink>,
        expectedStartPrevHash: String = "GENESIS"
    ): Boolean {
        if (links.isEmpty()) return true
        var expectedPrev = expectedStartPrevHash
        for (link in links) {
            if (!MessageDigest.isEqual(
                    link.prevHashHex.lowercase().toByteArray(Charsets.UTF_8),
                    expectedPrev.lowercase().toByteArray(Charsets.UTF_8)
                )
            ) {
                return false
            }
            val expectedHash = computeChainedAuditHash(
                prevHashHex = link.prevHashHex,
                entryId = link.entryId,
                actorUid = link.actorUid,
                action = link.action,
                category = link.category,
                details = link.details,
                timestampMillis = link.timestampMillis
            )
            if (!MessageDigest.isEqual(
                    expectedHash.toByteArray(Charsets.UTF_8),
                    link.hashHex.lowercase().toByteArray(Charsets.UTF_8)
                )
            ) {
                return false
            }
            expectedPrev = link.hashHex
        }
        return true
    }

    fun writeEncryptedTextFile(file: File, plaintext: String, aad: String = "noor_text_file"): Boolean {
        return runCatching {
            file.parentFile?.mkdirs()
            val enc = encryptString(plaintext, aad)
            val tmp = File(file.parentFile, "${file.name}.enc.tmp")
            tmp.writeText(enc, Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(enc, Charsets.UTF_8)
                tmp.delete()
            }
            true
        }.getOrDefault(false)
    }

    fun readEncryptedTextFile(file: File, aad: String = "noor_text_file"): String? {
        if (!file.exists() || !file.isFile) return null
        return runCatching {
            val raw = file.readText(Charsets.UTF_8)
            decryptStringOrPlaintext(raw, aad, onTamperFallback = "")
                .takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    /**
     * Encrypts binary bytes with Master AES-256-GCM key (`ENCF1` header + IV length + IV + ciphertext+tag).
     */
    fun encryptBytes(plainBytes: ByteArray, aad: String = "noor_file"): ByteArray {
        val key = getOrCreateMasterAesKey()
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORM)
        if (isRobolectricOrJvmWithoutKeystore()) {
            val iv = ByteArray(IV_BYTES).also { secureRandom.nextBytes(it) }
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        } else {
            cipher.init(Cipher.ENCRYPT_MODE, key)
        }
        cipher.updateAAD(aad.toByteArray(Charsets.UTF_8))
        val ciphertext = cipher.doFinal(plainBytes)
        val iv = cipher.iv
        val magic = FILE_MAGIC.toByteArray(Charsets.US_ASCII)
        val out = ByteArray(magic.size + 1 + iv.size + ciphertext.size)
        System.arraycopy(magic, 0, out, 0, magic.size)
        out[magic.size] = iv.size.toByte()
        System.arraycopy(iv, 0, out, magic.size + 1, iv.size)
        System.arraycopy(ciphertext, 0, out, magic.size + 1 + iv.size, ciphertext.size)
        return out
    }

    fun decryptBytes(encryptedBytes: ByteArray, aad: String = "noor_file"): ByteArray? {
        val magic = FILE_MAGIC.toByteArray(Charsets.US_ASCII)
        if (encryptedBytes.size <= magic.size + 2) return null
        for (i in magic.indices) {
            if (encryptedBytes[i] != magic[i]) return null
        }
        val ivLen = encryptedBytes[magic.size].toInt() and 0xFF
        if (ivLen < 12 || encryptedBytes.size <= magic.size + 1 + ivLen) return null
        return try {
            val iv = encryptedBytes.copyOfRange(magic.size + 1, magic.size + 1 + ivLen)
            val ciphertext = encryptedBytes.copyOfRange(magic.size + 1 + ivLen, encryptedBytes.size)
            val key = getOrCreateMasterAesKey()
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORM)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(aad.toByteArray(Charsets.UTF_8))
            cipher.doFinal(ciphertext)
        } catch (_: Throwable) {
            null
        }
    }

    fun isEncryptedFile(file: File): Boolean {
        if (!file.exists() || !file.isFile || file.length() < FILE_MAGIC.length + 14) return false
        return runCatching {
            val header = ByteArray(FILE_MAGIC.length)
            file.inputStream().use { input ->
                val read = input.read(header)
                read == FILE_MAGIC.length && String(header, Charsets.US_ASCII) == FILE_MAGIC
            }
        }.getOrDefault(false)
    }

    /**
     * Encrypts a file on disk into AES-256-GCM `ENCF1` format via atomic temp write + rename.
     */
    fun encryptFileInPlace(file: File, aad: String = "noor_recording"): Boolean {
        if (!file.exists() || !file.isFile || file.length() == 0L) return false
        if (isEncryptedFile(file)) return true
        return runCatching {
            val plain = file.readBytes()
            val enc = encryptBytes(plain, aad)
            plain.fill(0)
            val tmp = File(file.parentFile, "${file.name}.enc.tmp")
            tmp.writeBytes(enc)
            if (!tmp.renameTo(file)) {
                file.writeBytes(enc)
                tmp.delete()
            }
            true
        }.getOrDefault(false)
    }

    /**
     * Decrypts a previously encrypted `ENCF1` file (or reads legacy unencrypted file) to a temporary
     * playable file inside [tempDir] without altering the encrypted file on disk.
     */
    fun materializeReadableTempFile(source: File, tempDir: File, aad: String = "noor_recording"): File? {
        if (!source.exists() || !source.isFile) return null
        if (!isEncryptedFile(source)) return source
        return runCatching {
            if (!tempDir.exists()) tempDir.mkdirs()
            val encrypted = source.readBytes()
            val plain = decryptBytes(encrypted, aad) ?: return null
            val outFile = File(tempDir, "play_${System.currentTimeMillis()}_${source.nameWithoutExtension}.m4a")
            outFile.writeBytes(plain)
            plain.fill(0)
            outFile
        }.getOrNull()
    }

    /**
     * Securely overwrites & deletes temporary decrypted files when playback stops or recordings are deleted.
     */
    fun secureDeleteFile(file: File?) {
        if (file == null || !file.exists()) return
        runCatching {
            if (file.isFile && file.length() in 1L..25_000_000L) {
                val zeros = ByteArray(minOf(4096, file.length().toInt()))
                file.outputStream().use { out ->
                    var remaining = file.length()
                    while (remaining > 0) {
                        val chunk = minOf(zeros.size.toLong(), remaining).toInt()
                        out.write(zeros, 0, chunk)
                        remaining -= chunk
                    }
                }
            }
            file.delete()
        }
    }

    // ======================== PORTABLE ENCRYPTED BACKUP ENVELOPES ========================

    /**
     * Creates a portable, authenticated AES-256-GCM backup protected by a user passphrase
     * (PBKDF2WithHmacSHA256, 120,000 iterations, 16-byte random salt, 12-byte random IV).
     * Can be restored on ANY device using the same passphrase.
     */
    fun encryptBackupWithPassphrase(plaintextJson: String, passphrase: String): String {
        require(passphrase.trim().length >= 6) { "Passphrase must be at least 6 characters" }
        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { secureRandom.nextBytes(it) }
        val derivedKey = deriveAesKeyFromPassphrase(passphrase, salt, BACKUP_PBKDF2_ITERATIONS)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORM)
        cipher.init(Cipher.ENCRYPT_MODE, derivedKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(BACKUP_ENVELOPE_PASSWORD_V2.toByteArray(Charsets.UTF_8))
        val ciphertext = cipher.doFinal(plaintextJson.toByteArray(Charsets.UTF_8))

        return JSONObject().apply {
            put("app", "NOOR")
            put("format", BACKUP_ENVELOPE_PASSWORD_V2)
            put("cipher", AES_GCM_TRANSFORM)
            put("kdf", "PBKDF2WithHmacSHA256")
            put("iterations", BACKUP_PBKDF2_ITERATIONS)
            put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
            put("payload", Base64.encodeToString(ciphertext, Base64.NO_WRAP))
            put("createdAt", System.currentTimeMillis())
        }.toString(2)
    }

    /**
     * Creates a device-Keystore-sealed encrypted backup (AES-256-GCM + HMAC-SHA256 integrity seal)
     * when the user chooses device-bound quick encrypted backup without entering a custom passphrase.
     */
    fun encryptBackupWithDeviceVault(plaintextJson: String): String {
        val encrypted = encryptString(plaintextJson, aad = BACKUP_ENVELOPE_VAULT_V1)
        val hmac = computeIntegritySeal(encrypted, contextTag = BACKUP_ENVELOPE_VAULT_V1)
        return JSONObject().apply {
            put("app", "NOOR")
            put("format", BACKUP_ENVELOPE_VAULT_V1)
            put("cipher", "AndroidKeyStore-AES-256-GCM")
            put("hmacAlg", "HmacSHA256")
            put("hmac", hmac)
            put("payload", encrypted)
            put("createdAt", System.currentTimeMillis())
        }.toString(2)
    }

    /**
     * Detects whether [rawContent] is a password-protected NOOR backup (`NOOR_ENC_BACKUP_V2`).
     */
    fun requiresPassphraseForBackup(rawContent: String): Boolean {
        return runCatching {
            val root = JSONObject(rawContent.trim())
            root.optString("format") == BACKUP_ENVELOPE_PASSWORD_V2
        }.getOrDefault(false)
    }

    /**
     * Decrypts either:
     * - `NOOR_ENC_BACKUP_V2` (passphrase-protected AES-256-GCM)
     * - `NOOR_VAULT_BACKUP_V1` (device Keystore AES-256-GCM + HMAC-SHA256 verification)
     * - `"ENCv1:..."` (Keystore ciphertext snapshot)
     * - Legacy plaintext NOOR JSON backup (passed through unchanged)
     *
     * Returns null if an encrypted backup fails authentication (wrong passphrase or tampering).
     */
    fun decryptBackupEnvelopeIfNeeded(rawContent: String, passphrase: String = ""): String? {
        val trimmed = rawContent.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.startsWith(CIPHER_PREFIX)) {
            return decryptStringStrict(trimmed, aad = "room:backup_snapshot")
        }
        val root = runCatching { JSONObject(trimmed) }.getOrNull() ?: return null
        return when (root.optString("format")) {
            BACKUP_ENVELOPE_PASSWORD_V2 -> {
                if (passphrase.isBlank()) return null
                runCatching {
                    val iterations = root.optInt("iterations", BACKUP_PBKDF2_ITERATIONS)
                        .coerceIn(50_000, 1_000_000)
                    val salt = Base64.decode(root.getString("salt"), Base64.NO_WRAP)
                    val iv = Base64.decode(root.getString("iv"), Base64.NO_WRAP)
                    val payload = Base64.decode(root.getString("payload"), Base64.NO_WRAP)
                    val derivedKey = deriveAesKeyFromPassphrase(passphrase, salt, iterations)
                    val cipher = Cipher.getInstance(AES_GCM_TRANSFORM)
                    cipher.init(Cipher.DECRYPT_MODE, derivedKey, GCMParameterSpec(GCM_TAG_BITS, iv))
                    cipher.updateAAD(BACKUP_ENVELOPE_PASSWORD_V2.toByteArray(Charsets.UTF_8))
                    String(cipher.doFinal(payload), Charsets.UTF_8)
                }.getOrNull()
            }

            BACKUP_ENVELOPE_VAULT_V1 -> {
                val payload = root.optString("payload", "")
                val hmac = root.optString("hmac", "")
                if (payload.isBlank() || !verifyIntegritySeal(payload, hmac, BACKUP_ENVELOPE_VAULT_V1)) {
                    return null
                }
                decryptStringStrict(payload, aad = BACKUP_ENVELOPE_VAULT_V1)
            }

            else -> trimmed // Legacy plaintext JSON backup
        }
    }

    private fun deriveAesKeyFromPassphrase(
        passphrase: String,
        salt: ByteArray,
        iterations: Int
    ): SecretKeySpec {
        val chars = passphrase.toCharArray()
        val spec = PBEKeySpec(chars, salt, iterations, KEY_BITS)
        return try {
            val raw = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
            SecretKeySpec(raw, "AES")
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }

    private fun bytesToHex(bytes: ByteArray): String {
        val chars = CharArray(bytes.size * 2)
        val hexChars = "0123456789abcdef"
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            chars[i * 2] = hexChars[v ushr 4]
            chars[i * 2 + 1] = hexChars[v and 0x0F]
        }
        return String(chars)
    }
}
