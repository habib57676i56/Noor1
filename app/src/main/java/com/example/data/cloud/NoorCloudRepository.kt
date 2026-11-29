package com.example.data.cloud

import android.content.Context
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Cloud repository connected strictly to the provisioned named Firestore database
 * (`R.string.firestore_database_id`) and Firebase Auth.
 */
class NoorCloudRepository(private val appContext: Context) {

    private val databaseId: String = appContext.getString(R.string.firestore_database_id)
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance(databaseId) }
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    private fun currentUserOrNull(): FirebaseUser? = try {
        FirebaseAuth.getInstance().currentUser
    } catch (_: IllegalStateException) {
        null
    }

    private fun todayDateKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    // -------------------------------------------------------------------------
    // Current User Profile & Role Resolution
    // -------------------------------------------------------------------------

    suspend fun syncCurrentUserProfile(
        preferredLanguage: String,
        cityName: String,
        cityNameAr: String = cityName,
        latitude: Double = 21.4225,
        longitude: Double = 39.8262
    ): Result<UserAccountDoc> {
        val user = currentUserOrNull() ?: return Result.failure(IllegalStateException("Not authenticated"))
        return try {
            val docRef = db.collection("users").document(user.uid)
            val snap = docRef.get().await()
            val isOwner = FirebaseAuthHelper.isBootstrappedOwner(user)

            if (!snap.exists()) {
                val initialRole = if (isOwner) AdminRole.SUPER_ADMIN.key else AdminRole.USER.key
                val payload = mapOf(
                    "uid" to user.uid,
                    "email" to (user.email ?: ""),
                    "displayName" to (user.displayName?.take(80) ?: user.email?.substringBefore("@") ?: "NOOR Member"),
                    "role" to initialRole,
                    "status" to "ACTIVE",
                    "verified" to isOwner,
                    "verifiedBadgeLabel" to if (isOwner) "المالك الموثّق" else "",
                    "preferredLanguage" to preferredLanguage,
                    "cityName" to cityName.take(100),
                    "cityNameAr" to cityNameAr.take(100),
                    "latitude" to latitude.coerceIn(-90.0, 90.0),
                    "longitude" to longitude.coerceIn(-180.0, 180.0),
                    "adhkarCompleted" to 0L,
                    "quranVersesRead" to 0L,
                    "audioPlays" to 0L,
                    "tasbihCount" to 0L,
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                if (isOwner) {
                    ensureOwnerAdminRecord(user)
                }
                recordAuditLog("USER_REGISTERED", "AUTH", "INFO", "Account initialized (${initialRole})")
                incrementDailyAnalytics(newRegDelta = 1L, activeUsersDelta = 1L)
            } else {
                docRef.update(
                    mapOf(
                        "preferredLanguage" to preferredLanguage,
                        "cityName" to cityName.take(100),
                        "cityNameAr" to cityNameAr.take(100),
                        "latitude" to latitude.coerceIn(-90.0, 90.0),
                        "longitude" to longitude.coerceIn(-180.0, 180.0),
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                if (isOwner) {
                    ensureOwnerAdminRecord(user)
                }
                recordAuditLog("USER_SIGN_IN", "AUTH", "INFO", "Session verified via Google Sign-In")
                incrementDailyAnalytics(activeUsersDelta = 1L)
            }
            val fresh = docRef.get().await().toObject(UserAccountDoc::class.java)
                ?: UserAccountDoc(uid = user.uid, email = user.email ?: "", role = if (isOwner) "SUPER_ADMIN" else "USER")
            Result.success(fresh)
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "users/${user.uid}")
            Result.failure(e)
        }
    }

    suspend fun updateCurrentUserDisplayName(displayName: String): Result<Unit> {
        val clean = displayName.trim().take(80)
        if (clean.isBlank()) return Result.failure(IllegalArgumentException("Display name cannot be blank"))
        val user = currentUserOrNull() ?: return Result.failure(IllegalStateException("Not authenticated"))
        return try {
            val req = UserProfileChangeRequest.Builder()
                .setDisplayName(clean)
                .build()
            runCatching { user.updateProfile(req).await() }
            db.collection("users").document(user.uid).update(
                mapOf(
                    "displayName" to clean,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "users/${user.uid}")
            Result.failure(e)
        }
    }

    private suspend fun ensureOwnerAdminRecord(user: FirebaseUser) {
        try {
            val adminRef = db.collection("admins").document(user.uid)
            val snap = adminRef.get().await()
            if (!snap.exists()) {
                adminRef.set(
                    mapOf(
                        "uid" to user.uid,
                        "email" to (user.email ?: NoorPlatformConstants.PRIMARY_OWNER_EMAIL),
                        "role" to AdminRole.SUPER_ADMIN.key,
                        "permissions" to listOf("ALL", "GRANT_SUPER_ADMIN", "CMS_ALL", "USERS_ALL", "SYSTEM_ALL"),
                        "active" to true,
                        "grantedBy" to user.uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "admins/${user.uid}")
        }
    }

    fun observeCurrentUserProfile(uid: String): Flow<UserAccountDoc?> = callbackFlow {
        val reg = db.collection("users").document(uid).addSnapshotListener { snap, error ->
            if (error != null) {
                FirestoreErrorHandler.handleFirestoreError(error, OperationType.GET, "users/$uid")
                return@addSnapshotListener
            }
            trySend(snap?.toObject(UserAccountDoc::class.java))
        }
        awaitClose { reg.remove() }
    }

    fun observeMyAdminRecord(uid: String): Flow<AdminRoleDoc?> = callbackFlow {
        val reg = db.collection("admins").document(uid).addSnapshotListener { snap, error ->
            if (error != null) {
                // Non-admins get null quietly without breaking UI
                trySend(null)
                return@addSnapshotListener
            }
            trySend(snap?.toObject(AdminRoleDoc::class.java))
        }
        awaitClose { reg.remove() }
    }

    // -------------------------------------------------------------------------
    // Live Global App Config (App Name, Theme, Founder Profile, Contact, Flags)
    // -------------------------------------------------------------------------

    fun observeGlobalAppConfig(): Flow<GlobalAppConfigDoc> = callbackFlow {
        val reg = db.collection("app_config").document("global").addSnapshotListener { snap, error ->
            if (error != null) {
                FirestoreErrorHandler.handleFirestoreError(error, OperationType.GET, "app_config/global")
                trySend(GlobalAppConfigDoc())
                return@addSnapshotListener
            }
            trySend(snap?.toObject(GlobalAppConfigDoc::class.java) ?: GlobalAppConfigDoc())
        }
        awaitClose { reg.remove() }
    }

    /**
     * Fetches the freshest global app config directly from Firestore server (bypassing stale local cache)
     * so updated apps verify minSupportedVersion instantaneously.
     */
    suspend fun fetchGlobalAppConfigFromServer(): GlobalAppConfigDoc? = try {
        val snap = db.collection("app_config").document("global")
            .get(com.google.firebase.firestore.Source.SERVER)
            .await()
        snap.toObject(GlobalAppConfigDoc::class.java)
    } catch (_: Exception) {
        null
    }

    suspend fun saveGlobalAppConfig(config: GlobalAppConfigDoc): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        return try {
            val normalizedMinVer = AppVersionGate.normalizeVersionString(config.minSupportedVersion)
                .ifBlank { NoorPlatformConstants.APP_VERSION_NAME }
                .take(20)
            val payload = mapOf(
                "appNameAr" to config.appNameAr.trim().ifBlank { "نور" }.take(60),
                "appNameEn" to config.appNameEn.trim().ifBlank { "NOOR" }.take(60),
                "themePreset" to config.themePreset,
                "defaultLanguage" to config.defaultLanguage,
                "supportedLanguages" to config.supportedLanguages,
                "maintenanceMode" to config.maintenanceMode,
                "maintenanceMessageAr" to config.maintenanceMessageAr.take(400),
                "maintenanceMessageEn" to config.maintenanceMessageEn.take(400),
                "minSupportedVersion" to normalizedMinVer,
                "forceUpdateEnabled" to config.forceUpdateEnabled,
                "updateChannelUrl" to AppVersionGate.resolveSafeUpdateUrl(config.updateChannelUrl).take(300),
                "updateMessageAr" to config.updateMessageAr.trim().take(600),
                "updateMessageEn" to config.updateMessageEn.trim().take(600),
                "founderName" to config.founderName.trim().ifBlank { NoorPlatformConstants.FOUNDER_NAME },
                "founderTitleAr" to config.founderTitleAr.trim(),
                "founderTitleEn" to config.founderTitleEn.trim(),
                "founderProjectAr" to config.founderProjectAr.trim(),
                "founderProjectEn" to config.founderProjectEn.trim(),
                "founderBioAr" to config.founderBioAr.trim(),
                "founderBioEn" to config.founderBioEn.trim(),
                "supportEmail" to config.supportEmail.trim().ifBlank { NoorPlatformConstants.SUPPORT_EMAIL },
                "supportWhatsApp" to config.supportWhatsApp.trim().ifBlank { NoorPlatformConstants.SUPPORT_WHATSAPP },
                "supportTelegram" to config.supportTelegram.trim().ifBlank { NoorPlatformConstants.SUPPORT_TELEGRAM },
                "featureQuranEnabled" to config.featureQuranEnabled,
                "featureMushafImagesEnabled" to config.featureMushafImagesEnabled,
                "featureAudioEnabled" to config.featureAudioEnabled,
                "featureMemorizationEnabled" to config.featureMemorizationEnabled,
                "featureListeningAssessmentEnabled" to config.featureListeningAssessmentEnabled,
                "featureKhatmahEnabled" to config.featureKhatmahEnabled,
                "featureFastingEnabled" to config.featureFastingEnabled,
                "featureDailyWirdEnabled" to config.featureDailyWirdEnabled,
                "featureNotificationsEnabled" to config.featureNotificationsEnabled,
                "featureAdsEnabled" to config.featureAdsEnabled,
                "featureMosquesEnabled" to config.featureMosquesEnabled,
                "featureQiblaEnabled" to config.featureQiblaEnabled,
                "featureCalendarEnabled" to config.featureCalendarEnabled,
                "glassOpacity" to config.glassOpacity.coerceIn(0.45, 1.0),
                "effectsStarlightEnabled" to config.effectsStarlightEnabled,
                "effectsAuroraEnabled" to config.effectsAuroraEnabled,
                "effects3DSplashEnabled" to config.effects3DSplashEnabled,
                "effectsIntensity" to config.effectsIntensity.coerceIn(0.2, 1.5),
                "featureEcosystemHubEnabled" to config.featureEcosystemHubEnabled,
                "featureCosmicGlobeEnabled" to config.featureCosmicGlobeEnabled,
                "featureCalligraphyEnabled" to config.featureCalligraphyEnabled,
                "featureSanctuaryAudioEnabled" to config.featureSanctuaryAudioEnabled,
                "featureAstrolabeEnabled" to config.featureAstrolabeEnabled,
                "featureSoulRemedyEnabled" to config.featureSoulRemedyEnabled,
                "featureMiraclesProphetsEnabled" to config.featureMiraclesProphetsEnabled,
                "featureQuranUniverseEnabled" to config.featureQuranUniverseEnabled,
                "featureIrabSarfEnabled" to config.featureIrabSarfEnabled,
                "featureHaramainLiveEnabled" to config.featureHaramainLiveEnabled,
                "featureZakatMirathEnabled" to config.featureZakatMirathEnabled,
                "featureMutashabihatSeerahEnabled" to config.featureMutashabihatSeerahEnabled,
                "defaultCalcMethod" to config.defaultCalcMethod,
                "defaultReciterId" to config.defaultReciterId,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("app_config").document("global").set(payload).await()
            recordAuditLog("UPDATE_GLOBAL_CONFIG", "SETTINGS", "WARNING", "Updated live global settings (theme=${config.themePreset}, opacity=${config.glassOpacity}, maintenance=${config.maintenanceMode})")
            Result.success(Unit)
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "app_config/global")
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Announcements & Notification Center
    // -------------------------------------------------------------------------

    fun observeActiveAnnouncements(): Flow<List<AppAnnouncementDoc>> = callbackFlow {
        val reg = db.collection("announcements")
            .whereEqualTo("active", true)
            .limit(30)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "announcements")
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(AppAnnouncementDoc::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAllAnnouncementsAdmin(): Flow<List<AppAnnouncementDoc>> = callbackFlow {
        val reg = db.collection("announcements")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "announcements")
                    return@addSnapshotListener
                }
                trySend(snap?.documents?.mapNotNull { it.toObject(AppAnnouncementDoc::class.java) }.orEmpty())
            }
        awaitClose { reg.remove() }
    }

    suspend fun publishAnnouncement(
        id: String?,
        titleAr: String,
        titleEn: String,
        bodyAr: String,
        bodyEn: String,
        kind: String,
        active: Boolean,
        scheduledAtMillis: Long = 0L
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val docId = id?.takeIf { it.isNotBlank() } ?: "ann_${UUID.randomUUID().toString().take(10)}"
        return try {
            val payload = mapOf(
                "titleAr" to titleAr.trim().take(200),
                "titleEn" to titleEn.trim().take(200),
                "bodyAr" to bodyAr.trim().take(2000),
                "bodyEn" to bodyEn.trim().take(2000),
                "kind" to kind,
                "active" to active,
                "scheduledAtMillis" to scheduledAtMillis,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("announcements").document(docId).set(payload).await()
            recordAuditLog("PUBLISH_ANNOUNCEMENT", "SETTINGS", "INFO", "Published announcement $docId ($kind)")
            Result.success(docId)
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "announcements/$docId")
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncement(id: String): Result<Unit> = try {
        db.collection("announcements").document(id).delete().await()
        recordAuditLog("DELETE_ANNOUNCEMENT", "SETTINGS", "WARNING", "Deleted announcement $id")
        Result.success(Unit)
    } catch (e: Exception) {
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "announcements/$id")
        Result.failure(e)
    }

    // -------------------------------------------------------------------------
    // Islamic Content CMS (All 16 Categories + Workflow + Revisions)
    // -------------------------------------------------------------------------

    fun observePublishedCmsContent(): Flow<List<CmsContentDoc>> = callbackFlow {
        val reg = db.collection("cms_content")
            .whereEqualTo("status", CmsWorkflowStatus.PUBLISHED.key)
            .limit(200)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "cms_content")
                    return@addSnapshotListener
                }
                trySend(snap?.documents?.mapNotNull { it.toObject(CmsContentDoc::class.java) }.orEmpty())
            }
        awaitClose { reg.remove() }
    }

    fun observeAllCmsContentAdmin(): Flow<List<CmsContentDoc>> = callbackFlow {
        val reg = db.collection("cms_content")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(250)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "cms_content")
                    return@addSnapshotListener
                }
                trySend(snap?.documents?.mapNotNull { it.toObject(CmsContentDoc::class.java) }.orEmpty())
            }
        awaitClose { reg.remove() }
    }

    fun observeCmsRevisionsAdmin(contentId: String): Flow<List<CmsRevisionDoc>> = callbackFlow {
        val reg = db.collection("cms_revisions")
            .whereEqualTo("contentId", contentId)
            .limit(50)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "cms_revisions")
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(CmsRevisionDoc::class.java) }
                    ?.sortedByDescending { it.version }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun upsertCmsContent(
        item: CmsContentDoc,
        changeSummary: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val docId = item.id.ifBlank { "cms_${UUID.randomUUID().toString().take(10)}" }
        val nextVersion = if (item.id.isBlank()) 1 else (item.version + 1).coerceAtLeast(1)
        return try {
            val payload = mapOf(
                "category" to item.category,
                "subCategory" to item.subCategory.take(64),
                "titleAr" to item.titleAr.trim().take(300),
                "titleEn" to item.titleEn.trim().take(300),
                "bodyAr" to item.bodyAr.trim().take(12000),
                "bodyEn" to item.bodyEn.trim().take(12000),
                "transliteration" to item.transliteration.trim().take(4000),
                "sourceAr" to item.sourceAr.trim().take(400),
                "sourceEn" to item.sourceEn.trim().take(400),
                "gradingAr" to item.gradingAr.trim().take(120),
                "gradingEn" to item.gradingEn.trim().take(120),
                "repetitionCount" to item.repetitionCount.coerceIn(1, 1000),
                "audioUrl" to item.audioUrl.trim().take(500),
                "status" to item.status,
                "version" to nextVersion,
                "scheduledAtMillis" to item.scheduledAtMillis.coerceAtLeast(0L),
                "updatedBy" to uid,
                "createdAt" to (item.createdAt ?: FieldValue.serverTimestamp()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("cms_content").document(docId).set(payload).await()

            val revId = "rev_${docId}_v${nextVersion}_${System.currentTimeMillis() % 10000}"
            db.collection("cms_revisions").document(revId).set(
                mapOf(
                    "contentId" to docId,
                    "version" to nextVersion,
                    "status" to item.status,
                    "bodyAr" to item.bodyAr.trim().take(12000),
                    "bodyEn" to item.bodyEn.trim().take(12000),
                    "sourceAr" to item.sourceAr.trim().take(400),
                    "repetitionCount" to item.repetitionCount.coerceIn(1, 1000),
                    "changeSummary" to changeSummary.take(500),
                    "editorUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            recordAuditLog("CMS_UPSERT", "CMS", "INFO", "Saved $docId v$nextVersion [${item.category}] -> ${item.status}")
            Result.success(docId)
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "cms_content/$docId")
            Result.failure(e)
        }
    }

    suspend fun deleteCmsContent(contentId: String): Result<Unit> = try {
        db.collection("cms_content").document(contentId).delete().await()
        recordAuditLog("CMS_DELETE", "CMS", "WARNING", "Deleted CMS item $contentId")
        Result.success(Unit)
    } catch (e: Exception) {
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "cms_content/$contentId")
        Result.failure(e)
    }

    // -------------------------------------------------------------------------
    // User Management & RBAC (Admin Dashboard)
    // -------------------------------------------------------------------------

    fun observeAllUsersAdmin(): Flow<List<UserAccountDoc>> = callbackFlow {
        val reg = db.collection("users")
            .limit(200)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "users")
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(UserAccountDoc::class.java) }
                    ?.sortedByDescending { it.lastActiveAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun updateUserByAdmin(
        targetUid: String,
        displayName: String,
        status: String,
        verified: Boolean,
        role: String,
        targetEmail: String,
        verifiedBadgeLabel: String = ""
    ): Result<Unit> {
        val actorUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        if (targetEmail.equals(NoorPlatformConstants.PRIMARY_OWNER_EMAIL, ignoreCase = true) &&
            (role != AdminRole.SUPER_ADMIN.key || status != "ACTIVE")
        ) {
            return Result.failure(IllegalStateException("Cannot demote or suspend the primary verified Owner."))
        }
        return try {
            db.collection("users").document(targetUid).update(
                mapOf(
                    "displayName" to displayName.trim().take(100),
                    "status" to status,
                    "verified" to verified,
                    "verifiedBadgeLabel" to verifiedBadgeLabel.trim().take(40),
                    "role" to role,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val adminRole = AdminRole.fromKey(role)
            if (adminRole.isPrivileged && status == "ACTIVE") {
                db.collection("admins").document(targetUid).set(
                    mapOf(
                        "uid" to targetUid,
                        "email" to targetEmail,
                        "role" to adminRole.key,
                        "permissions" to permissionsForRole(adminRole),
                        "active" to true,
                        "grantedBy" to actorUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else if (!targetEmail.equals(NoorPlatformConstants.PRIMARY_OWNER_EMAIL, ignoreCase = true)) {
                db.collection("admins").document(targetUid).delete().await()
            }

            recordAuditLog("USER_ADMIN_UPDATE", "USER_MGMT", "WARNING", "Updated $targetUid -> role=$role, status=$status, verified=$verified")
            Result.success(Unit)
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun quickToggleUserVerification(
        targetUid: String,
        verified: Boolean,
        badgeLabel: String = if (verified) "موثّق" else ""
    ): Result<Unit> {
        return try {
            db.collection("users").document(targetUid).update(
                mapOf(
                    "verified" to verified,
                    "verifiedBadgeLabel" to badgeLabel.trim().take(40),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordAuditLog("USER_VERIFICATION_TOGGLE", "USER_MGMT", "INFO", "Set verified=$verified for $targetUid")
            Result.success(Unit)
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun deleteUserAccountAdmin(targetUid: String, targetEmail: String): Result<Unit> {
        if (targetEmail.equals(NoorPlatformConstants.PRIMARY_OWNER_EMAIL, ignoreCase = true)) {
            return Result.failure(IllegalStateException("Primary Owner account is protected from deletion."))
        }
        return try {
            db.collection("users").document(targetUid).delete().await()
            try {
                db.collection("admins").document(targetUid).delete().await()
            } catch (_: Exception) {
            }
            recordAuditLog("USER_DELETE", "USER_MGMT", "CRITICAL", "Deleted user account $targetUid ($targetEmail)")
            Result.success(Unit)
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "users/$targetUid")
            Result.failure(e)
        }
    }

    private fun permissionsForRole(role: AdminRole): List<String> = when (role) {
        AdminRole.SUPER_ADMIN -> listOf("ALL", "GRANT_SUPER_ADMIN", "CMS_ALL", "USERS_ALL", "SYSTEM_ALL")
        AdminRole.ADMIN -> listOf("CMS_EDIT", "CMS_PUBLISH", "USERS_MANAGE", "SUPPORT_REPLY", "ANNOUNCEMENTS")
        AdminRole.CONTENT_MODERATOR -> listOf("CMS_EDIT", "CMS_VERIFY", "CMS_PUBLISH")
        AdminRole.SUPPORT_AGENT -> listOf("SUPPORT_VIEW", "SUPPORT_REPLY")
        AdminRole.USER -> emptyList()
    }

    // -------------------------------------------------------------------------
    // Support Tickets & User Reports
    // -------------------------------------------------------------------------

    suspend fun submitSupportTicket(
        ticketType: String,
        subject: String,
        message: String,
        userNameFallback: String
    ): Result<String> {
        val user = currentUserOrNull() ?: return Result.failure(IllegalStateException("Sign in required"))
        val docId = "tkt_${UUID.randomUUID().toString().take(10)}"
        return try {
            db.collection("support_tickets").document(docId).set(
                mapOf(
                    "userId" to user.uid,
                    "userEmail" to (user.email ?: ""),
                    "userName" to (user.displayName ?: userNameFallback).take(100),
                    "ticketType" to ticketType,
                    "subject" to subject.trim().take(200),
                    "message" to message.trim().take(4000),
                    "status" to "OPEN",
                    "adminReply" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docId)
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, "support_tickets/$docId")
            Result.failure(e)
        }
    }

    fun observeMySupportTickets(uid: String): Flow<List<SupportTicketDoc>> = callbackFlow {
        val reg = db.collection("support_tickets")
            .whereEqualTo("userId", uid)
            .limit(40)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "support_tickets")
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(SupportTicketDoc::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAllSupportTicketsAdmin(): Flow<List<SupportTicketDoc>> = callbackFlow {
        val reg = db.collection("support_tickets")
            .limit(100)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "support_tickets")
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(SupportTicketDoc::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun replyToSupportTicket(ticketId: String, status: String, reply: String): Result<Unit> = try {
        db.collection("support_tickets").document(ticketId).update(
            mapOf(
                "status" to status,
                "adminReply" to reply.trim().take(4000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        recordAuditLog("SUPPORT_TICKET_UPDATE", "SYSTEM", "INFO", "Updated ticket $ticketId -> $status")
        Result.success(Unit)
    } catch (e: Exception) {
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "support_tickets/$ticketId")
        Result.failure(e)
    }

    fun observeUserReportsAdmin(): Flow<List<UserReportDoc>> = callbackFlow {
        val reg = db.collection("user_reports")
            .limit(100)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "user_reports")
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(UserReportDoc::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun submitUserReport(targetType: String, targetId: String, reason: String): Result<String> {
        val uid = currentUserOrNull()?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        val docId = "rep_${UUID.randomUUID().toString().take(10)}"
        return try {
            db.collection("user_reports").document(docId).set(
                mapOf(
                    "reporterId" to uid,
                    "targetType" to targetType.take(64),
                    "targetId" to targetId.take(128),
                    "reason" to reason.trim().take(1500),
                    "status" to "PENDING",
                    "resolutionNote" to "",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docId)
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, "user_reports/$docId")
            Result.failure(e)
        }
    }

    suspend fun resolveUserReport(reportId: String, status: String, note: String): Result<Unit> = try {
        db.collection("user_reports").document(reportId).update(
            mapOf(
                "status" to status,
                "resolutionNote" to note.trim().take(1000)
            )
        ).await()
        recordAuditLog("RESOLVE_USER_REPORT", "USER_MGMT", "INFO", "Report $reportId -> $status")
        Result.success(Unit)
    } catch (e: Exception) {
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "user_reports/$reportId")
        Result.failure(e)
    }

    // -------------------------------------------------------------------------
    // Audit Logs & Real Daily Analytics Telemetry
    // -------------------------------------------------------------------------

    suspend fun recordAuditLog(
        action: String,
        category: String,
        severity: String,
        details: String
    ) {
        val user = currentUserOrNull() ?: return
        val logId = "log_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        try {
            db.collection("audit_logs").document(logId).set(
                mapOf(
                    "actorUid" to user.uid,
                    "actorEmail" to (user.email ?: ""),
                    "action" to action.take(150),
                    "category" to category,
                    "severity" to severity,
                    "details" to details.take(2000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, "audit_logs/$logId")
        }
    }

    fun observeAuditLogsAdmin(): Flow<List<AuditLogDoc>> = callbackFlow {
        val reg = db.collection("audit_logs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "audit_logs")
                    return@addSnapshotListener
                }
                trySend(snap?.documents?.mapNotNull { it.toObject(AuditLogDoc::class.java) }.orEmpty())
            }
        awaitClose { reg.remove() }
    }

    suspend fun incrementDailyAnalytics(
        activeUsersDelta: Long = 0L,
        newRegDelta: Long = 0L,
        quranVersesDelta: Long = 0L,
        adhkarDelta: Long = 0L,
        audioPlaysDelta: Long = 0L,
        tasbihDelta: Long = 0L,
        section: String? = null
    ) {
        if (currentUserOrNull() == null) return
        val key = todayDateKey()
        val updates = mutableMapOf<String, Any>(
            "dateKey" to key,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (activeUsersDelta > 0) updates["activeUsers"] = FieldValue.increment(activeUsersDelta)
        if (newRegDelta > 0) updates["newRegistrations"] = FieldValue.increment(newRegDelta)
        if (quranVersesDelta > 0) updates["quranVersesRead"] = FieldValue.increment(quranVersesDelta)
        if (adhkarDelta > 0) updates["adhkarCompleted"] = FieldValue.increment(adhkarDelta)
        if (audioPlaysDelta > 0) updates["audioPlays"] = FieldValue.increment(audioPlaysDelta)
        if (tasbihDelta > 0) updates["tasbihTaps"] = FieldValue.increment(tasbihDelta)
        when (section) {
            "home" -> updates["sectionHomeHits"] = FieldValue.increment(1L)
            "quran" -> updates["sectionQuranHits"] = FieldValue.increment(1L)
            "adhkar" -> updates["sectionAdhkarHits"] = FieldValue.increment(1L)
            "audio" -> updates["sectionAudioHits"] = FieldValue.increment(1L)
        }
        try {
            db.collection("analytics_daily").document(key).set(updates, SetOptions.merge()).await()
            val uid = auth.currentUser?.uid
            if (uid != null && (quranVersesDelta > 0 || adhkarDelta > 0 || audioPlaysDelta > 0 || tasbihDelta > 0)) {
                val userUpdates = mutableMapOf<String, Any>(
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (quranVersesDelta > 0) userUpdates["quranVersesRead"] = FieldValue.increment(quranVersesDelta)
                if (adhkarDelta > 0) userUpdates["adhkarCompleted"] = FieldValue.increment(adhkarDelta)
                if (audioPlaysDelta > 0) userUpdates["audioPlays"] = FieldValue.increment(audioPlaysDelta)
                if (tasbihDelta > 0) userUpdates["tasbihCount"] = FieldValue.increment(tasbihDelta)
                db.collection("users").document(uid).update(userUpdates).await()
            }
        } catch (_: Exception) {
            // Non-blocking telemetry
        }
    }

    fun observeAnalyticsDailyAdmin(): Flow<List<DailyAnalyticsDoc>> = callbackFlow {
        val reg = db.collection("analytics_daily")
            .orderBy("dateKey", Query.Direction.DESCENDING)
            .limit(30)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "analytics_daily")
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(DailyAnalyticsDoc::class.java) }
                    ?.sortedBy { it.dateKey }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    // -------------------------------------------------------------------------
    // Administrative Advertisement Cards (Super Admin Exclusive — Zero 3P SDKs)
    // -------------------------------------------------------------------------

    fun observeEnabledAdCards(): Flow<List<AdCardDoc>> = callbackFlow {
        val reg = db.collection("ad_cards")
            .whereEqualTo("enabled", true)
            .limit(30)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "ad_cards")
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(AdCardDoc::class.java) }
                    ?.sortedWith(compareBy<AdCardDoc> { it.displayOrder }.thenByDescending { it.updatedAt?.seconds ?: 0L })
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAllAdCardsAdmin(): Flow<List<AdCardDoc>> = callbackFlow {
        val reg = db.collection("ad_cards")
            .limit(60)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "ad_cards")
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(AdCardDoc::class.java) }
                    ?.sortedWith(compareBy<AdCardDoc> { it.displayOrder }.thenByDescending { it.updatedAt?.seconds ?: 0L })
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun upsertAdCard(card: AdCardDoc): Result<String> {
        val uid = currentUserOrNull()?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        if (!AdPlacement.isAllowedPlacement(card.placement)) {
            return Result.failure(IllegalArgumentException("Placement is not allowed for NOOR ad cards"))
        }
        if (!NoorSecurityValidators.isSafeOptionalHttpsUrl(card.destinationUrl)) {
            return Result.failure(IllegalArgumentException("Destination link must use https://"))
        }
        val docId = card.id.ifBlank { "ad_${UUID.randomUUID().toString().take(10)}" }
        val safeImageUrl = card.imageUrl.trim().take(500).let {
            if (it.startsWith("https://", ignoreCase = true)) it else ""
        }
        return try {
            val payload = mapOf(
                "titleAr" to card.titleAr.trim().take(180),
                "titleEn" to card.titleEn.trim().take(180),
                "descriptionAr" to card.descriptionAr.trim().take(600),
                "descriptionEn" to card.descriptionEn.trim().take(600),
                "imageUrl" to safeImageUrl,
                "destinationUrl" to card.destinationUrl.trim().take(500),
                "placement" to AdPlacement.fromKey(card.placement).key,
                "enabled" to card.enabled,
                "startAtMillis" to card.startAtMillis.coerceAtLeast(0L),
                "endAtMillis" to card.endAtMillis.coerceAtLeast(0L),
                "displayOrder" to card.displayOrder.coerceIn(1, 999),
                "impressionsCount" to card.impressionsCount.coerceAtLeast(0L),
                "clicksCount" to card.clicksCount.coerceAtLeast(0L),
                "createdBy" to (card.createdBy.ifBlank { uid }),
                "createdAt" to (card.createdAt ?: FieldValue.serverTimestamp()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("ad_cards").document(docId).set(payload).await()
            recordAuditLog("AD_CARD_UPSERT", "ADS", "INFO", "Saved ad card $docId (${card.placement}, enabled=${card.enabled})")
            Result.success(docId)
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "ad_cards/$docId")
            Result.failure(e)
        }
    }

    suspend fun deleteAdCard(adId: String): Result<Unit> = try {
        db.collection("ad_cards").document(adId).delete().await()
        recordAuditLog("AD_CARD_DELETE", "ADS", "WARNING", "Deleted ad card $adId")
        Result.success(Unit)
    } catch (e: Exception) {
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "ad_cards/$adId")
        Result.failure(e)
    }

    suspend fun recordAdImpression(adId: String) {
        if (currentUserOrNull() == null || adId.isBlank()) return
        try {
            db.collection("ad_cards").document(adId).update(
                mapOf(
                    "impressionsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Non-blocking basic counter
        }
    }

    suspend fun recordAdClick(adId: String) {
        if (currentUserOrNull() == null || adId.isBlank()) return
        try {
            db.collection("ad_cards").document(adId).update(
                mapOf(
                    "clicksCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Non-blocking basic counter
        }
    }

    // -------------------------------------------------------------------------
    // Admin-to-User Messaging & Notifications (Broadcast, Group & Direct)
    // -------------------------------------------------------------------------

    fun observeBroadcastAndGroupMessages(): Flow<List<AdminMessageDoc>> = callbackFlow {
        val reg = db.collection("admin_messages")
            .whereIn("targetType", listOf("ALL", "GROUP"))
            .limit(60)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "admin_messages")
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(AdminMessageDoc::class.java) }
                    ?.filter { it.active }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeDirectMessagesForUser(uid: String): Flow<List<AdminMessageDoc>> = callbackFlow {
        val reg = db.collection("admin_messages")
            .whereEqualTo("targetUserUid", uid)
            .limit(60)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "admin_messages")
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(AdminMessageDoc::class.java) }
                    ?.filter { it.active }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAllAdminMessagesAdmin(): Flow<List<AdminMessageDoc>> = callbackFlow {
        val reg = db.collection("admin_messages")
            .limit(100)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "admin_messages")
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(AdminMessageDoc::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun sendAdminMessage(message: AdminMessageDoc): Result<String> {
        val user = currentUserOrNull() ?: return Result.failure(IllegalStateException("Not authenticated"))
        val docId = message.id.ifBlank { "msg_${UUID.randomUUID().toString().take(10)}" }
        val safeImageUrl = message.imageUrl.trim().take(500).let {
            if (it.startsWith("https://", ignoreCase = true)) it else ""
        }
        return try {
            val payload = mapOf(
                "targetType" to message.targetType.uppercase(Locale.US),
                "targetGroup" to message.targetGroup.uppercase(Locale.US),
                "targetUserUid" to message.targetUserUid.trim().take(128),
                "targetUserEmail" to message.targetUserEmail.trim().take(254),
                "titleAr" to message.titleAr.trim().take(200),
                "titleEn" to message.titleEn.trim().take(200),
                "bodyAr" to message.bodyAr.trim().take(2500),
                "bodyEn" to message.bodyEn.trim().take(2500),
                "messageType" to AdminMessageType.fromKey(message.messageType).key,
                "priority" to AdminMessagePriority.fromKey(message.priority).key,
                "imageUrl" to safeImageUrl,
                "scheduledAtMillis" to message.scheduledAtMillis.coerceAtLeast(0L),
                "active" to message.active,
                "readByUids" to message.readByUids.take(200),
                "createdBy" to user.uid,
                "createdByEmail" to (user.email ?: ""),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("admin_messages").document(docId).set(payload).await()
            recordAuditLog(
                "SEND_ADMIN_MESSAGE",
                "MESSAGING",
                "INFO",
                "Sent ${message.messageType} (${message.priority}) to ${message.targetType}:${message.targetGroup.ifBlank { message.targetUserUid }}"
            )
            Result.success(docId)
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "admin_messages/$docId")
            Result.failure(e)
        }
    }

    suspend fun markAdminMessageReadCloud(messageId: String): Result<Unit> {
        val uid = currentUserOrNull()?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        return try {
            db.collection("admin_messages").document(messageId).update(
                mapOf("readByUids" to FieldValue.arrayUnion(uid))
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "admin_messages/$messageId")
            Result.failure(e)
        }
    }

    suspend fun deleteAdminMessage(messageId: String): Result<Unit> = try {
        db.collection("admin_messages").document(messageId).delete().await()
        recordAuditLog("DELETE_ADMIN_MESSAGE", "MESSAGING", "WARNING", "Deleted admin message $messageId")
        Result.success(Unit)
    } catch (e: Exception) {
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "admin_messages/$messageId")
        Result.failure(e)
    }

    // -------------------------------------------------------------------------
    // Custom Reciters (Super Admin Reciter Studio -> Live Reciters List)
    // -------------------------------------------------------------------------

    fun observeCustomReciters(): Flow<List<CustomReciterDoc>> = callbackFlow {
        val reg = db.collection("custom_reciters")
            .whereEqualTo("active", true)
            .limit(100)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(CustomReciterDoc::class.java) }
                    ?.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun upsertCustomReciterCloud(doc: CustomReciterDoc): Result<String> {
        val user = currentUserOrNull() ?: return Result.failure(IllegalStateException("Not authenticated"))
        val docId = doc.id.ifBlank { "crec_${UUID.randomUUID().toString().take(10)}" }
        val safeUrl = doc.audioUrl.trim().take(500).let {
            if (it.startsWith("https://", ignoreCase = true)) it else ""
        }
        return try {
            db.collection("custom_reciters").document(docId).set(
                mapOf(
                    "nameAr" to doc.nameAr.trim().take(100),
                    "nameEn" to doc.nameEn.trim().take(100),
                    "styleAr" to doc.styleAr.trim().take(60),
                    "styleEn" to doc.styleEn.trim().take(60),
                    "surahTitleAr" to doc.surahTitleAr.trim().take(120),
                    "surahTitleEn" to doc.surahTitleEn.trim().take(120),
                    "surahNumber" to doc.surahNumber.coerceIn(1, 114),
                    "audioUrl" to safeUrl,
                    "fileName" to doc.fileName.trim().take(140),
                    "addedBy" to user.uid,
                    "addedByEmail" to (user.email ?: ""),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordAuditLog("UPSERT_CUSTOM_RECITER", "CMS", "INFO", "Published custom reciter ${doc.nameAr} ($docId)")
            Result.success(docId)
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "custom_reciters/$docId")
            Result.failure(e)
        }
    }

    suspend fun deleteCustomReciterCloud(reciterId: String): Result<Unit> = try {
        db.collection("custom_reciters").document(reciterId).delete().await()
        recordAuditLog("DELETE_CUSTOM_RECITER", "CMS", "WARNING", "Deleted custom reciter $reciterId")
        Result.success(Unit)
    } catch (e: Exception) {
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "custom_reciters/$reciterId")
        Result.failure(e)
    }
}

