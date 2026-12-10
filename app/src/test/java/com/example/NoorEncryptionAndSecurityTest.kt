package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.db.HalaqahCircleEntity
import com.example.data.local.db.HalaqahStudentEntity
import com.example.data.local.db.HalaqahTeacherEntity
import com.example.data.local.db.NoorDatabase
import com.example.data.local.db.QuranPersonalNoteEntity
import com.example.data.local.prefs.QadaPrayerStore
import com.example.data.local.prefs.UserPreferencesRepository
import com.example.data.remote.QuranApiService
import com.example.data.repository.EcosystemRepository
import com.example.data.repository.NoorRepository
import com.example.audio.AdhanDuplicateGuard
import com.example.domain.model.AppLanguage
import com.example.domain.model.PrayerName
import com.example.domain.qada.QadaPrayerType
import com.example.domain.seerah.SeerahAtlasEngine
import com.example.domain.tasbih.RealisticTasbihCatalog
import com.example.notifications.LockScreenAyahController
import com.example.notifications.SunnahReminderConfig
import com.example.notifications.SunnahRemindersManager
import com.example.security.LocalAdminSecurityManager
import com.example.security.NoorAppCheckState
import com.example.security.NoorBiometricLockManager
import com.example.security.NoorCryptoVault
import com.example.security.NoorEncryptedPrefs
import com.example.security.NoorSecurityGuard
import com.example.security.configureAppCheck
import com.example.ui.admin.AdminCardStyle
import com.example.ui.admin.AdminConsoleDesignPrefs
import com.example.ui.admin.AdminThemePreset
import com.example.ui.screens.NoorTourPreferences
import com.example.ui.theme.NoorShapeStyle
import com.example.ui.theme.NoorThemePreset
import com.example.util.NoorLauncherIconPreset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class NoorEncryptionAndSecurityTest {

    @Test
    fun aes256GcmVault_encryptsWithRandomizedIvsAndEnforcesAadAndTamperChecks() {
        val secret = "ملاحظة شخصية سرية جداً للشيخ أحمد 123"
        val enc1 = NoorCryptoVault.encryptString(secret, aad = "note:1")
        val enc2 = NoorCryptoVault.encryptString(secret, aad = "note:1")

        assertTrue(NoorCryptoVault.isEncryptedValue(enc1))
        assertTrue(NoorCryptoVault.isEncryptedValue(enc2))
        assertNotEquals("Same plaintext must produce unique random IV ciphertexts", enc1, enc2)
        assertFalse("Ciphertext must not leak plaintext", enc1.contains("أحمد"))

        // Valid strict decryption
        assertEquals(secret, NoorCryptoVault.decryptStringStrict(enc1, aad = "note:1"))

        // Wrong AAD (context transplantation attack) MUST be rejected
        assertNull(NoorCryptoVault.decryptStringStrict(enc1, aad = "note:2"))

        // Tampered ciphertext MUST be rejected by 128-bit GCM auth tag
        val corrupted = enc1.dropLast(4) + "AAAA"
        assertNull(NoorCryptoVault.decryptStringStrict(corrupted, aad = "note:1"))
        assertEquals("FALLBACK", NoorCryptoVault.decryptStringOrPlaintext(corrupted, aad = "note:1", onTamperFallback = "FALLBACK"))

        // Legacy pre-v4.2.30 plaintext reads transparently for zero-loss upgrade
        assertEquals("legacy plain note", NoorCryptoVault.decryptStringOrPlaintext("legacy plain note", aad = "note:1"))
    }

    @Test
    fun hmacSha256IntegritySeal_detectsSingleCharacterTampering() {
        val payload = "{\"role\":\"SUPER_ADMIN\",\"version\":\"4.2.30\"}"
        val seal = NoorCryptoVault.computeIntegritySeal(payload, contextTag = "admin_audit")
        assertEquals(64, seal.length)
        assertTrue(NoorCryptoVault.verifyIntegritySeal(payload, seal, contextTag = "admin_audit"))
        assertFalse(NoorCryptoVault.verifyIntegritySeal(payload.replace("4.2.30", "4.2.29"), seal, contextTag = "admin_audit"))
        assertFalse(NoorCryptoVault.verifyIntegritySeal(payload, seal, contextTag = "other_context"))
    }

    @Test
    fun portableAndDeviceBackups_encryptAndRejectWrongPassphraseOrTampering() {
        val sensitiveJson = "{\"app\":\"NOOR\",\"userName\":\"أسامة الحافظ\",\"notes\":[\"سري\"]}"

        // 1. Portable PBKDF2-120k + AES-256-GCM passphrase-protected backup
        val passEnvelope = NoorCryptoVault.encryptBackupWithPassphrase(sensitiveJson, "NoorStrongPass#2026")
        assertTrue(NoorCryptoVault.requiresPassphraseForBackup(passEnvelope))
        assertFalse("Encrypted backup must not contain plaintext name", passEnvelope.contains("أسامة"))

        val envJson = JSONObject(passEnvelope)
        assertEquals(NoorCryptoVault.BACKUP_ENVELOPE_PASSWORD_V2, envJson.getString("format"))
        assertEquals(120_000, envJson.getInt("iterations"))

        // Correct passphrase decrypts cleanly
        assertEquals(sensitiveJson, NoorCryptoVault.decryptBackupEnvelopeIfNeeded(passEnvelope, "NoorStrongPass#2026"))

        // Wrong passphrase or empty passphrase fails cleanly
        assertNull(NoorCryptoVault.decryptBackupEnvelopeIfNeeded(passEnvelope, "WrongPassword123"))
        assertNull(NoorCryptoVault.decryptBackupEnvelopeIfNeeded(passEnvelope, ""))

        // Tampered envelope fails GCM tag check
        val tamperedEnv = JSONObject(passEnvelope).apply { put("payload", "AAAA" + getString("payload").drop(4)) }.toString()
        assertNull(NoorCryptoVault.decryptBackupEnvelopeIfNeeded(tamperedEnv, "NoorStrongPass#2026"))

        // 2. Device Keystore + HMAC-SHA256 sealed backup
        val vaultEnvelope = NoorCryptoVault.encryptBackupWithDeviceVault(sensitiveJson)
        assertFalse(NoorCryptoVault.requiresPassphraseForBackup(vaultEnvelope))
        assertFalse(vaultEnvelope.contains("أسامة"))
        assertEquals(sensitiveJson, NoorCryptoVault.decryptBackupEnvelopeIfNeeded(vaultEnvelope))

        // Tampered HMAC rejected
        val tamperedVault = JSONObject(vaultEnvelope).apply { put("hmac", "0".repeat(64)) }.toString()
        assertNull(NoorCryptoVault.decryptBackupEnvelopeIfNeeded(tamperedVault))
    }

    @Test
    fun encryptedBinaryFileLifecycle_encryptsMaterializesAndSecurelyWipes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val recDir = File(context.filesDir, "test_enc_rec_${System.nanoTime()}").apply { mkdirs() }
        val tmpDir = File(context.cacheDir, "test_enc_tmp_${System.nanoTime()}").apply { mkdirs() }
        try {
            val file = File(recDir, "sample.m4a")
            val fakeAudioBytes = ByteArray(2048) { (it % 127).toByte() }
            file.writeBytes(fakeAudioBytes)

            assertTrue(NoorCryptoVault.encryptFileInPlace(file, aad = "noor_recording"))
            assertTrue(NoorCryptoVault.isEncryptedFile(file))
            assertNotEquals(fakeAudioBytes.toList(), file.readBytes().toList())

            val materialized = NoorCryptoVault.materializeReadableTempFile(file, tmpDir, aad = "noor_recording")
            assertNotNull(materialized)
            assertEquals(fakeAudioBytes.toList(), materialized!!.readBytes().toList())

            // Wrong AAD cannot decrypt audio file
            assertNull(NoorCryptoVault.materializeReadableTempFile(file, tmpDir, aad = "wrong_aad"))

            NoorCryptoVault.secureDeleteFile(materialized)
            assertFalse(materialized.exists())
            NoorCryptoVault.secureDeleteFile(file)
            assertFalse(file.exists())
        } finally {
            recDir.deleteRecursively()
            tmpDir.deleteRecursively()
        }
    }

    @Test
    fun encryptedPrefsAndStores_migrateLegacyPlaintextAndStoreCiphertext() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsName = "test_mig_prefs_${System.nanoTime()}"
        val rawSp = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        rawSp.edit()
            .putString("legacy_token", "legacy_secret_val")
            .putInt("legacy_count", 42)
            .putFloat("legacy_alpha", 0.35f)
            .putBoolean("legacy_flag", true)
            .putStringSet("legacy_set", setOf("NR1122", "NR3344"))
            .apply()

        val encPrefs = NoorEncryptedPrefs.open(context, prefsName)
        // First read transparently returns legacy values and migrates them to ENCv1 ciphertext
        assertEquals("legacy_secret_val", encPrefs.getString("legacy_token"))
        assertEquals(42, encPrefs.getInt("legacy_count", 0))
        assertEquals(0.35f, encPrefs.getFloat("legacy_alpha", 0f), 0.001f)
        assertTrue(encPrefs.getBoolean("legacy_flag", false))
        assertEquals(setOf("NR1122", "NR3344"), encPrefs.getStringSet("legacy_set"))

        val storedCipher = rawSp.getString("legacy_token", "")!!
        assertTrue("Migrated value on disk must be ENCv1 encrypted", NoorCryptoVault.isEncryptedValue(storedCipher))
        assertFalse(rawSp.contains("legacy_count")) // raw int key deleted after encryption

        // QadaPrayerStore stores encrypted counts
        val qada = QadaPrayerStore(context)
        qada.setRemainingExact(QadaPrayerType.FAJR, 120)
        assertEquals(120, qada.state.value.entries[QadaPrayerType.FAJR]?.remaining)
    }

    @Test
    fun localAdminPbkdf2_uses120kIterationsAndVerifiesLegacy65kHashes() {
        val digest = LocalAdminSecurityManager.hashPasscode("StrongPass@2026")
        assertTrue(digest.hashHex.startsWith("v2\$120000\$"))
        assertTrue(LocalAdminSecurityManager.verifyPasscode("StrongPass@2026", digest.hashHex, digest.saltHex))
        assertFalse(LocalAdminSecurityManager.verifyPasscode("WrongPass@2026", digest.hashHex, digest.saltHex))

        // Verify legacy v1 / 65,536-iteration hash (without v2 prefix) remains supported so admins aren't locked out
        val saltBytes = ByteArray(16) { (it + 1).toByte() }
        val saltHex = saltBytes.joinToString("") { "%02x".format(it) }
        val spec = PBEKeySpec("LegacyAdmin123".toCharArray(), saltBytes, 65_536, 256)
        val rawHash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        val legacyHashHex = rawHash.joinToString("") { "%02x".format(it) }
        assertTrue(LocalAdminSecurityManager.verifyPasscode("LegacyAdmin123", legacyHashHex, saltHex))
    }

    @Test
    fun roomRepositories_storeCiphertextOnDiskAndDecryptCleanlyOnReadAndBackup() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, NoorDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val prefs = UserPreferencesRepository(context)
        val noorRepo = NoorRepository(db.noorDao(), prefs, QuranApiService.create())
        val ecoRepo = EcosystemRepository(db.ecosystemDao(), db.noorDao(), context)

        prefs.setUserName("عبدالرحمن المتقن")
        assertEquals("عبدالرحمن المتقن", prefs.preferencesFlow.first().userName)

        // Check DataStore/Room encryption at rest for personal notes, teachers, and students
        ecoRepo.savePersonalNote(
            QuranPersonalNoteEntity(surahNumber = 2, ayahNumber = 255, noteText = "آية الكرسي — ورد يومي خاص")
        )
        ecoRepo.addLibraryNote(bookId = "book1", noteText = "فائدة مهمة في النية")
        val circleId = ecoRepo.saveCircle(HalaqahCircleEntity(name = "حلقة الفجر", description = "تثبيت", level = "متقدم", circleType = "HIFZ", scheduleText = "فجراً"))
        ecoRepo.saveTeacher(HalaqahTeacherEntity(fullName = "الشيخ خالد", phone = "+966500001111", specialization = "حفص"))
        ecoRepo.saveStudent(HalaqahStudentEntity(fullName = "يوسف", age = 13, guardianContact = "0555999888", circleId = circleId, memorizedJuz = 10, memorizedPages = 200))

        // Raw SQLite DAO rows contain ciphertext instead of plaintext PII
        val rawNote = db.ecosystemDao().observePersonalNotes().first().first().noteText
        val rawLibNote = db.ecosystemDao().observeAllLibraryNotes().first().first().noteText
        val rawPhone = db.ecosystemDao().observeTeachers().first().first().phone
        val rawGuardian = db.ecosystemDao().observeStudents().first().first().guardianContact
        assertTrue(NoorCryptoVault.isEncryptedValue(rawNote))
        assertTrue(NoorCryptoVault.isEncryptedValue(rawLibNote))
        assertTrue(NoorCryptoVault.isEncryptedValue(rawPhone))
        assertTrue(NoorCryptoVault.isEncryptedValue(rawGuardian))

        // Decrypted Flow streams return exact clean plaintext for UI
        assertEquals("آية الكرسي — ورد يومي خاص", ecoRepo.personalNotes.first().first().noteText)
        assertEquals("فائدة مهمة في النية", ecoRepo.libraryNotes.first().first().noteText)
        assertEquals("+966500001111", ecoRepo.teachers.first().first().phone)
        assertEquals("0555999888", ecoRepo.students.first().first().guardianContact)

        // Rollback snapshot row in Room is ENCv1-encrypted at rest
        noorRepo.createRollbackSnapshot("Before security upgrade")
        val rawSnapshot = db.noorDao().observeBackupSnapshots().first().first().payloadJson
        assertTrue(NoorCryptoVault.isEncryptedValue(rawSnapshot))
        assertTrue(noorRepo.importBackupJson(rawSnapshot))

        // Portable encrypted ecosystem backup roundtrip
        val ecoEnc = ecoRepo.buildEncryptedEcosystemBackup("admin", "EcoPass2026!")
        assertTrue(NoorCryptoVault.requiresPassphraseForBackup(ecoEnc))
        assertFalse(ecoEnc.contains("0555999888"))
        val ecoSummary = ecoRepo.restoreFromEcosystemBackupJson(ecoEnc, "admin", "EcoPass2026!")
        assertTrue(ecoSummary.studentsImported >= 1)

        db.close()
    }

    @Test
    fun networkSecurityGuard_blocksCleartextHttpAndValidatesHttpsUrls() {
        assertTrue(NoorSecurityGuard.isStrictHttpsUrl("https://api.alquran.cloud/v1/surah"))
        assertFalse(NoorSecurityGuard.isStrictHttpsUrl("http://api.alquran.cloud/v1/surah"))
        assertFalse(NoorSecurityGuard.isStrictHttpsUrl("javascript:alert(1)"))
        assertFalse(NoorSecurityGuard.isStrictHttpsUrl("file:///etc/passwd"))

        val client = NoorSecurityGuard.hardenOkHttpClient(OkHttpClient.Builder()).build()
        var blockedCleartext = false
        try {
            client.newCall(Request.Builder().url("http://example.com/test").build()).execute()
        } catch (_: SecurityException) {
            blockedCleartext = true
        }
        assertTrue("Hardened OkHttpClient must throw SecurityException on http:// requests", blockedCleartext)
    }

    @Test
    fun hkdfDomainSeparationAndTamperEvidentAuditHashChain_detectForgedOrDeletedLinks() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 1. HKDF-SHA256 subkey isolation: identical payload under different domains MUST yield distinct MACs
        val keyA = NoorCryptoVault.deriveSubkeyBytes("noor:hkdf:domain_a", 32)
        val keyB = NoorCryptoVault.deriveSubkeyBytes("noor:hkdf:domain_b", 32)
        assertEquals(32, keyA.size)
        assertNotEquals(keyA.toList(), keyB.toList())

        val macA = NoorCryptoVault.computeDomainHmac("audit_chain_v1", "payload_123")
        val macB = NoorCryptoVault.computeDomainHmac("session_vault_v1", "payload_123")
        assertNotEquals(macA, macB)
        assertTrue(NoorCryptoVault.verifyDomainHmac("audit_chain_v1", "payload_123", macA))
        assertFalse(NoorCryptoVault.verifyDomainHmac("session_vault_v1", "payload_123", macA))

        // 2. Cryptographic audit hash chain detects single-field forgery or middle link removal
        val h1 = NoorCryptoVault.computeChainedAuditHash("GENESIS", "e1", "admin", "LOGIN", "SECURITY", "ok", 1000L)
        val h2 = NoorCryptoVault.computeChainedAuditHash(h1, "e2", "admin", "THEME_CHANGE", "ADMIN", "emerald", 2000L)
        val h3 = NoorCryptoVault.computeChainedAuditHash(h2, "e3", "admin", "ICON_CHANGE", "ADMIN", "kaaba_3d", 3000L)
        val link1 = NoorCryptoVault.ChainedAuditLink("e1", "admin", "LOGIN", "SECURITY", "ok", 1000L, "GENESIS", h1)
        val link2 = NoorCryptoVault.ChainedAuditLink("e2", "admin", "THEME_CHANGE", "ADMIN", "emerald", 2000L, h1, h2)
        val link3 = NoorCryptoVault.ChainedAuditLink("e3", "admin", "ICON_CHANGE", "ADMIN", "kaaba_3d", 3000L, h2, h3)

        assertTrue(NoorCryptoVault.verifyAuditChain(listOf(link1, link2, link3)))
        assertFalse(NoorCryptoVault.verifyAuditChain(listOf(link1, link2.copy(details = "forged"), link3)))
        assertFalse(NoorCryptoVault.verifyAuditChain(listOf(link1, link3))) // deleted middle entry breaks chain

        // 3. EcosystemRepository.logAudit records valid linked encrypted audit entries
        val db = Room.inMemoryDatabaseBuilder(context, NoorDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val ecoRepo = EcosystemRepository(db.ecosystemDao(), db.noorDao(), context)
        ecoRepo.logAudit("super_owner", "UPDATE_DESIGN", "CONFIG", "INFO", "Applied Cordoba theme")
        ecoRepo.logAudit("super_owner", "VERIFY_SHIELD", "SECURITY", "INFO", "Verified integrity")
        val (count, valid) = ecoRepo.verifyLocalAuditChainIntegrity()
        assertTrue("Expected at least 2 chained audit links", count >= 2)
        assertTrue("Audit hash chain must verify intact", valid)
        db.close()
    }

    @Test
    fun encryptedDiskTextCache_andRuntimeIntegrityShield_operateWithoutPlaintextLeaks() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tempFile = File(context.cacheDir, "video_enc_test_${System.nanoTime()}.json")
        try {
            val catalogJson = """{"server":"archive.org","dir":"/test","files":[{"name":"درس_التجويد.mp4"}]}"""
            assertTrue(NoorCryptoVault.writeEncryptedTextFile(tempFile, catalogJson, aad = "video_cache:test_item"))
            val rawDiskText = tempFile.readText(Charsets.UTF_8)
            assertTrue(rawDiskText.startsWith("ENCv1:"))
            assertFalse("Encrypted cache file must not leak plaintext titles", rawDiskText.contains("التجويد"))

            assertEquals(catalogJson, NoorCryptoVault.readEncryptedTextFile(tempFile, aad = "video_cache:test_item"))
            assertNull("Mismatched AAD must reject cache file decryption", NoorCryptoVault.readEncryptedTextFile(tempFile, aad = "video_cache:other_item"))
        } finally {
            tempFile.delete()
        }

        val runtimeReport = NoorSecurityGuard.checkRuntimeIntegrity(context)
        assertTrue(runtimeReport.statusLevel in setOf("HARDENED", "ACTIVE", "CAUTION"))
        val posture = NoorSecurityGuard.inspectSecurityPosture(context)
        assertEquals(256, posture.aesGcmBits)
        assertTrue(posture.hkdfSha256Enabled)
        assertTrue(posture.tamperEvidentAuditChain)
        assertTrue(posture.encryptedDiskCaches)
    }

    @Test
    fun migratedFeaturePrefsStores_persistCleanlyThroughNoorEncryptedPrefs() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 1. AdhanDuplicateGuard
        AdhanDuplicateGuard.clearAll(context)
        assertTrue(AdhanDuplicateGuard.shouldAllowPlayback(context, PrayerName.FAJR, nowMillis = 1_000_000L))
        AdhanDuplicateGuard.markPlayed(context, PrayerName.FAJR, nowMillis = 1_000_000L)
        assertFalse(AdhanDuplicateGuard.shouldAllowPlayback(context, PrayerName.FAJR, nowMillis = 1_060_000L))

        // 2. RealisticTasbihCatalog
        RealisticTasbihCatalog.saveSelectedThemeId(context, RealisticTasbihCatalog.themes.last().id)
        assertEquals(RealisticTasbihCatalog.themes.last().id, RealisticTasbihCatalog.loadSelectedThemeId(context))

        // 3. SeerahAtlasEngine
        val updated = SeerahAtlasEngine.toggleSunnahCompleted(context, "sunnah_test_1")
        assertTrue(updated.contains("sunnah_test_1"))
        assertTrue(SeerahAtlasEngine.loadCompletedSunnahs(context).contains("sunnah_test_1"))

        // 4. NoorTourPreferences
        NoorTourPreferences.markCompleted(context)
        assertTrue(NoorTourPreferences.hasCompletedTour(context))
        NoorTourPreferences.reset(context)
        assertFalse(NoorTourPreferences.hasCompletedTour(context))

        // 5. SunnahRemindersManager & LockScreenAyahController
        SunnahRemindersManager.saveAndSchedule(
            context,
            SunnahReminderConfig(kahfFridayEnabled = true, witrPrayerEnabled = true),
            AppLanguage.ARABIC
        )
        val loadedSunnah = SunnahRemindersManager.load(context)
        assertTrue(loadedSunnah.kahfFridayEnabled)
        assertTrue(loadedSunnah.witrPrayerEnabled)

        LockScreenAyahController.selectWisdomAndRefresh(context, 7, AppLanguage.ARABIC)
        assertEquals(7, LockScreenAyahController.getSelectedIndex(context))
    }

    @Test
    fun v4231DesignStudioAnd3DLauncherIcons_exposeAllThemesShapesAndEncryptedAdminPrefs() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // Main App Themes & UI Shapes
        assertEquals(10, NoorThemePreset.entries.size)
        assertEquals(NoorThemePreset.CORDOBA_ROSE_GOLD, NoorThemePreset.fromKey("cordoba_rose_gold"))
        assertEquals(4, NoorShapeStyle.entries.size)
        assertEquals(NoorShapeStyle.ROYAL_CHAMFER, NoorShapeStyle.fromKey("royal_chamfer"))

        // Super Admin Console Themes & Shapes
        assertEquals(5, AdminThemePreset.entries.size)
        assertEquals(AdminThemePreset.AMETHYST_NEBULA, AdminThemePreset.fromKey("amethyst_nebula"))
        assertEquals(4, AdminCardStyle.entries.size)
        assertEquals(AdminCardStyle.ROYAL_BEVEL, AdminCardStyle.fromKey("royal_bevel"))

        AdminConsoleDesignPrefs.setAdminConsoleDesign(
            context,
            AdminThemePreset.ROYAL_EMERALD_GOLD.key,
            AdminCardStyle.FLOATING_CAPSULE.key
        )
        assertEquals(AdminThemePreset.ROYAL_EMERALD_GOLD.key, AdminConsoleDesignPrefs.state.value.adminThemeKey)
        assertEquals(AdminCardStyle.FLOATING_CAPSULE.key, AdminConsoleDesignPrefs.state.value.adminCardStyleKey)

        // Colorful 3D Launcher Icons (6 distinct presets including Emerald & Gold CGI 3D)
        assertEquals(6, NoorLauncherIconPreset.entries.size)
        assertTrue(NoorLauncherIconPreset.entries.all { it.previewDrawableRes != 0 && it.labelAr.contains("3D") })
    }

    @Test
    fun v4237BiometricLockAppCheckAndFullRoomEncryptionAudit_operateCleanly() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 1. Biometric Lock settings persist via AES-256-GCM encrypted prefs
        NoorBiometricLockManager.setRequireBiometricAdmin(context, true)
        NoorBiometricLockManager.setRequireBiometricNotes(context, true)
        assertTrue(NoorBiometricLockManager.state.value.requireBiometricAdmin)
        assertTrue(NoorBiometricLockManager.state.value.requireBiometricNotes)

        val posture = NoorSecurityGuard.inspectSecurityPosture(context)
        assertTrue(posture.biometricAdminEnabled)
        assertTrue(posture.biometricNotesEnabled)
        assertTrue(posture.databaseEncryptionVerified)

        // Reset toggles cleanly after verifying persistence
        NoorBiometricLockManager.setRequireBiometricAdmin(context, false)
        NoorBiometricLockManager.setRequireBiometricNotes(context, false)
        assertFalse(NoorBiometricLockManager.state.value.requireBiometricAdmin)
        assertFalse(NoorBiometricLockManager.state.value.requireBiometricNotes)

        // 2. Room Database Full Encryption Audit reports 100% encrypted sensitive fields + intact HMAC chain
        val db = Room.inMemoryDatabaseBuilder(context, NoorDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val ecoRepo = EcosystemRepository(db.ecosystemDao(), db.noorDao(), context)
        ecoRepo.savePersonalNote(QuranPersonalNoteEntity(surahNumber = 1, ayahNumber = 1, noteText = "ملاحظة مشفرة"))
        ecoRepo.saveTeacher(HalaqahTeacherEntity(fullName = "الشيخ علي", phone = "0501234567", specialization = "تجويد"))
        ecoRepo.logAudit("owner", "AUDIT_CHECK", "SECURITY", "INFO", "Encrypted audit entry")

        val report = ecoRepo.runFullDatabaseEncryptionAudit()
        assertTrue(report.auditedFields >= 3)
        assertEquals(report.auditedFields, report.encryptedFields)
        assertEquals(0, report.legacyPlaintextFields)
        assertTrue(report.auditChainLinks >= 1)
        assertTrue(report.auditChainIntact)
        db.close()

        // 3. App Check initializer handles missing FirebaseApp / debug intent extras gracefully without crashing
        val intent = android.content.Intent().putExtra("FIREBASE_APPCHECK_DEBUG_TOKEN", "test-debug-token-uuid")
        configureAppCheck(context, intent)
        assertTrue(NoorAppCheckState.providerLabel.isNotBlank())
    }

    @Test
    fun phase2SecurityHardening_enforcesAutoLockPinCooldownAndDomainPinning() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 1. Auto-Lock Inactivity Timeout & Recents Privacy
        NoorBiometricLockManager.setCustomPin(context, "5824")
        NoorBiometricLockManager.setRequireAppLock(context, true)
        NoorBiometricLockManager.setHideScreenInRecents(context, true)
        NoorBiometricLockManager.setAutoLockTimeoutSec(context, 60)

        NoorBiometricLockManager.recordAppBackgrounded(context, nowMs = 1_000_000L)
        assertFalse("Should not relock before 60s elapse", NoorBiometricLockManager.shouldRelockOnResume(context, nowMs = 1_030_000L))

        NoorBiometricLockManager.recordAppBackgrounded(context, nowMs = 2_000_000L)
        assertTrue("Should relock after >= 60s elapsed", NoorBiometricLockManager.shouldRelockOnResume(context, nowMs = 2_065_000L))

        NoorBiometricLockManager.setAutoLockTimeoutSec(context, -1)
        NoorBiometricLockManager.recordAppBackgrounded(context, nowMs = 3_000_000L)
        assertFalse("Launch-only (-1) never relocks on resume", NoorBiometricLockManager.shouldRelockOnResume(context, nowMs = 9_000_000L))

        // 2. Brute-force PIN lockout guard (5 wrong attempts -> 30s cooldown)
        val t0 = 5_000_000L
        repeat(5) { idx ->
            assertFalse(NoorBiometricLockManager.verifyCustomPinAt(context, "0000", nowMs = t0 + idx * 100L))
        }
        assertTrue(NoorBiometricLockManager.remainingPinLockoutSeconds(context, nowMs = t0 + 1_000L) > 0)
        // Even correct PIN is rejected while locked out
        assertFalse(NoorBiometricLockManager.verifyCustomPinAt(context, "5824", nowMs = t0 + 5_000L))
        // After cooldown expires, correct PIN succeeds & resets counter
        assertTrue(NoorBiometricLockManager.verifyCustomPinAt(context, "5824", nowMs = t0 + 35_000L))
        assertEquals(0, NoorBiometricLockManager.state.value.failedPinAttempts)

        // 3. Domain Certificate Pinning + SSRF local host block
        NoorSecurityGuard.configureDomainCertificatePins(
            context,
            "api.alquran.cloud",
            setOf("sha256/AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
        )
        val posture = NoorSecurityGuard.inspectSecurityPosture(context)
        assertTrue(posture.hideScreenInRecents)
        assertEquals(-1, posture.autoLockTimeoutSec)
        assertTrue(posture.pinBruteForceGuardActive)
        assertTrue(posture.configuredTlsPinCount >= 1)

        val hardenedClient = NoorSecurityGuard.hardenOkHttpClient(OkHttpClient.Builder()).build()
        assertNotNull(hardenedClient.certificatePinner)
        var ssrfBlocked = false
        try {
            hardenedClient.newCall(Request.Builder().url("https://127.0.0.1/secret").build()).execute()
        } catch (_: SecurityException) {
            ssrfBlocked = true
        }
        assertTrue("Localhost HTTPS SSRF host must be blocked", ssrfBlocked)

        // Clean up global static state
        NoorSecurityGuard.clearConfiguredDomainPins(context)
        NoorBiometricLockManager.setHideScreenInRecents(context, false)
        NoorBiometricLockManager.setRequireAppLock(context, false)
        NoorBiometricLockManager.setAutoLockTimeoutSec(context, 0)
        NoorBiometricLockManager.clearCustomPin(context)
    }
}
