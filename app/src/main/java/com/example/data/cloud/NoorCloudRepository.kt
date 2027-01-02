package com.example.data.cloud

import android.content.Context
import com.example.R
import com.example.security.NoorEncryptedPrefs
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.Timestamp
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * High-scale cloud repository (1,000,000+ user architecture) connected strictly to the
 * provisioned named Firestore database (`R.string.firestore_database_id`) and Firebase Auth.
 */
class NoorCloudRepository(private val appContext: Context) {

    private val databaseId: String = appContext.getString(R.string.firestore_database_id)
    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(databaseId).apply {
            runCatching {
                firestoreSettings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(
                        PersistentCacheSettings.newBuilder()
                            .setSizeBytes(CloudScaleManager.FIRESTORE_DISK_CACHE_BYTES)
                            .build()
                    )
                    .build()
            }
        }
    }
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    // 1M-User Scalability Controllers
    private val analyticsBatcher = CloudScaleManager.AnalyticsWriteBatcher()
    private val adTelemetrySampler = CloudScaleManager.AdTelemetrySampler()
    private val lastServerFetchMs = ConcurrentHashMap<String, Long>()
    private val messageTargetTypeCache = ConcurrentHashMap<String, String>()
    private val localConfigUpdates = MutableSharedFlow<GlobalAppConfigDoc>(extraBufferCapacity = 4)
    private val globalGatePrefs by lazy {
        NoorEncryptedPrefs.open(appContext, "noor_global_gate_cache")
    }
    private val competitionsPrefs by lazy {
        NoorEncryptedPrefs.open(appContext, "noor_official_competitions_cache")
    }
    private val localCompetitionsOverride = MutableStateFlow<Map<String, CompetitionDoc>>(emptyMap())
    private val localDeletedCompetitionIds = MutableStateFlow<Set<String>>(emptySet())

    init {
        val cached = readCachedCompetitionsFromPrefs()
        if (cached.isNotEmpty()) {
            localCompetitionsOverride.value = cached.associateBy { it.id }
        }
    }

    private fun readCachedCompetitionsFromPrefs(): List<CompetitionDoc> = runCatching {
        val raw = competitionsPrefs.getString("items_json", null) ?: return emptyList()
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").trim()
                val titleAr = obj.optString("titleAr", "").trim()
                if (id.isBlank() || titleAr.isBlank()) continue
                val rewardsArr = obj.optJSONArray("rankRewards")
                val rewards = buildList {
                    if (rewardsArr != null) {
                        for (j in 0 until rewardsArr.length()) {
                            val r = rewardsArr.optString(j, "").trim()
                            if (r.isNotBlank()) add(r)
                        }
                    }
                }
                add(
                    CompetitionDoc(
                        id = id,
                        titleAr = titleAr,
                        titleEn = obj.optString("titleEn", titleAr),
                        subtitleAr = obj.optString("subtitleAr", ""),
                        subtitleEn = obj.optString("subtitleEn", ""),
                        prizeAr = obj.optString("prizeAr", ""),
                        prizeEn = obj.optString("prizeEn", ""),
                        winnersCount = obj.optInt("winnersCount", 3).coerceIn(1, 20),
                        rankRewards = rewards,
                        category = obj.optString("category", "MIXED_SCHOLARS"),
                        difficulty = obj.optString("difficulty", "SCHOLAR"),
                        questionCount = obj.optInt("questionCount", 12).coerceIn(5, 40),
                        passThreshold = obj.optInt("passThreshold", 80).coerceIn(50, 100),
                        secondsPerQuestion = obj.optInt("secondsPerQuestion", 22).coerceIn(10, 120),
                        maxHearts = obj.optInt("maxHearts", 3).coerceIn(1, 5),
                        active = obj.optBoolean("active", true),
                        createdBy = obj.optString("createdBy", "")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun writeCachedCompetitionsToPrefs(items: Collection<CompetitionDoc>) {
        runCatching {
            val arr = JSONArray()
            items.take(60).forEach { doc ->
                if (doc.id.isBlank() || doc.titleAr.isBlank()) return@forEach
                val rewardsArr = JSONArray()
                doc.rankRewards.take(20).forEach { rewardsArr.put(it) }
                arr.put(
                    JSONObject().apply {
                        put("id", doc.id)
                        put("titleAr", doc.titleAr)
                        put("titleEn", doc.titleEn)
                        put("subtitleAr", doc.subtitleAr)
                        put("subtitleEn", doc.subtitleEn)
                        put("prizeAr", doc.prizeAr)
                        put("prizeEn", doc.prizeEn)
                        put("winnersCount", doc.winnersCount.coerceIn(1, 20))
                        put("rankRewards", rewardsArr)
                        put("category", doc.category)
                        put("difficulty", doc.difficulty)
                        put("questionCount", doc.questionCount)
                        put("passThreshold", doc.passThreshold)
                        put("secondsPerQuestion", doc.secondsPerQuestion)
                        put("maxHearts", doc.maxHearts)
                        put("active", doc.active)
                        put("createdBy", doc.createdBy)
                    }
                )
            }
            competitionsPrefs.putString("items_json", arr.toString())
        }
    }

    @Volatile
    private var lastProfileSyncAtMs: Long = 0L

    @Volatile
    private var lastProfileSyncSignature: String = ""

    private fun currentUserOrNull(): FirebaseUser? = try {
        FirebaseAuth.getInstance().currentUser
    } catch (_: IllegalStateException) {
        null
    }

    private fun todayDateKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun invalidateCacheKey(cacheKey: String) {
        lastServerFetchMs.remove(cacheKey)
    }

    /**
     * Cache-first + jittered TTL server refresh flow.
     * Replaces always-open real-time WebSocket listeners for read-mostly global collections so
     * 1,000,000 concurrent users hold 0 idle Firestore listeners and serve instantaneously from the
     * 100 MB persistent local disk cache.
     */
    private fun <T> cacheFirstTtlQueryFlow(
        cacheKey: String,
        ttlMs: Long,
        queryProvider: () -> Query,
        mapper: (List<DocumentSnapshot>) -> List<T>
    ): Flow<List<T>> = flow {
        val query = queryProvider()
        var hasCachedData = false
        val cachedDocs = runCatching { query.get(Source.CACHE).await().documents }.getOrNull()
        if (!cachedDocs.isNullOrEmpty()) {
            hasCachedData = true
            emit(mapper(cachedDocs))
        }

        while (true) {
            val now = System.currentTimeMillis()
            val lastFetch = lastServerFetchMs[cacheKey] ?: 0L
            val jitteredTtl = CloudScaleManager.jitteredIntervalMs(ttlMs)
            val elapsed = now - lastFetch

            if (!hasCachedData || lastFetch == 0L || elapsed >= jitteredTtl) {
                runCatching {
                    val serverDocs = query.get(Source.SERVER).await().documents
                    lastServerFetchMs[cacheKey] = System.currentTimeMillis()
                    hasCachedData = true
                    emit(mapper(serverDocs))
                }.onFailure { err ->
                    if (!hasCachedData) {
                        FirestoreErrorHandler.handleFirestoreError(err, OperationType.LIST, cacheKey)
                    }
                }
                delay(CloudScaleManager.jitteredIntervalMs(ttlMs))
            } else {
                val remaining = (jitteredTtl - elapsed).coerceAtLeast(5_000L)
                delay(remaining)
            }
        }
    }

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
            val isOwner = FirebaseAuthHelper.isBootstrappedOwner(user)
            val safeCity = cityName.take(100)
            val safeCityAr = cityNameAr.take(100)
            val safeLat = latitude.coerceIn(-90.0, 90.0)
            val safeLon = longitude.coerceIn(-180.0, 180.0)
            val installedVer = AppVersionGate.resolveInstalledVersion(appContext).take(32)
            val installedVerCode = AppVersionGate.resolveInstalledVersionCode(appContext).coerceAtLeast(0L)
            val deviceModel = ("${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}").trim().take(64)
            val osApiLevel = android.os.Build.VERSION.SDK_INT.toLong()
            val signature = "${user.uid}|$preferredLanguage|$safeCity|$safeCityAr|$installedVer|$installedVerCode"
            val nowMs = System.currentTimeMillis()

            // Try local cache first when throttled & unchanged to save 2–3 Firestore round-trips per app open
            val signatureChanged = signature != lastProfileSyncSignature
            if (!isOwner && !CloudScaleManager.shouldSyncUserProfile(lastProfileSyncAtMs, nowMs, signatureChanged)) {
                val cached = runCatching { docRef.get(Source.CACHE).await().toObject(UserAccountDoc::class.java) }.getOrNull()
                if (cached != null) {
                    return Result.success(cached)
                }
            }

            val snap = docRef.get().await()
            val resolved: UserAccountDoc
            if (!snap.exists()) {
                val initialRole = if (isOwner) AdminRole.SUPER_ADMIN.key else AdminRole.USER.key
                val displayName = user.displayName?.take(80) ?: user.email?.substringBefore("@") ?: "NOOR Member"
                val payload = mapOf(
                    "uid" to user.uid,
                    "email" to (user.email ?: ""),
                    "displayName" to displayName,
                    "role" to initialRole,
                    "status" to "ACTIVE",
                    "verified" to isOwner,
                    "verifiedBadgeLabel" to if (isOwner) "المالك الموثّق" else "",
                    "preferredLanguage" to preferredLanguage,
                    "cityName" to safeCity,
                    "cityNameAr" to safeCityAr,
                    "latitude" to safeLat,
                    "longitude" to safeLon,
                    "adhkarCompleted" to 0L,
                    "quranVersesRead" to 0L,
                    "audioPlays" to 0L,
                    "tasbihCount" to 0L,
                    "appVersion" to installedVer,
                    "appVersionCode" to installedVerCode,
                    "deviceModel" to deviceModel,
                    "osApiLevel" to osApiLevel,
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                if (isOwner) {
                    ensureOwnerAdminRecord(user)
                    recordAuditLog("USER_REGISTERED", "AUTH", "INFO", "Owner account initialized (${initialRole})")
                }
                incrementDailyAnalytics(newRegDelta = 1L, activeUsersDelta = 1L)
                resolved = UserAccountDoc(
                    id = user.uid,
                    uid = user.uid,
                    email = user.email ?: "",
                    displayName = displayName,
                    role = initialRole,
                    status = "ACTIVE",
                    verified = isOwner,
                    verifiedBadgeLabel = if (isOwner) "المالك الموثّق" else "",
                    preferredLanguage = preferredLanguage,
                    cityName = safeCity,
                    cityNameAr = safeCityAr,
                    latitude = safeLat,
                    longitude = safeLon,
                    appVersion = installedVer,
                    appVersionCode = installedVerCode,
                    deviceModel = deviceModel,
                    osApiLevel = osApiLevel
                )
            } else {
                val existing = snap.toObject(UserAccountDoc::class.java)
                    ?: UserAccountDoc(uid = user.uid, email = user.email ?: "", role = if (isOwner) "SUPER_ADMIN" else "USER")
                val fieldsChanged = existing.preferredLanguage != preferredLanguage ||
                    existing.cityName != safeCity ||
                    existing.cityNameAr != safeCityAr ||
                    existing.appVersion != installedVer ||
                    existing.appVersionCode != installedVerCode ||
                    existing.osApiLevel != osApiLevel
                if (fieldsChanged || CloudScaleManager.shouldSyncUserProfile(lastProfileSyncAtMs, nowMs, signatureChanged)) {
                    docRef.update(
                        mapOf(
                            "preferredLanguage" to preferredLanguage,
                            "cityName" to safeCity,
                            "cityNameAr" to safeCityAr,
                            "latitude" to safeLat,
                            "longitude" to safeLon,
                            "appVersion" to installedVer,
                            "appVersionCode" to installedVerCode,
                            "deviceModel" to deviceModel,
                            "osApiLevel" to osApiLevel,
                            "lastActiveAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                if (isOwner) {
                    ensureOwnerAdminRecord(user)
                    recordAuditLog("ADMIN_SIGN_IN", "AUTH", "INFO", "Owner session verified via Google Sign-In")
                }
                // Regular user sign-ins no longer flood audit_logs (saves 1M+ writes/day!)
                incrementDailyAnalytics(activeUsersDelta = 1L)
                resolved = existing.copy(
                    preferredLanguage = preferredLanguage,
                    cityName = safeCity,
                    cityNameAr = safeCityAr,
                    latitude = safeLat,
                    longitude = safeLon,
                    appVersion = installedVer,
                    appVersionCode = installedVerCode,
                    deviceModel = deviceModel,
                    osApiLevel = osApiLevel
                )
            }
            lastProfileSyncAtMs = nowMs
            lastProfileSyncSignature = signature
            Result.success(resolved)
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

    fun observeCurrentUserProfile(uid: String): Flow<UserAccountDoc?> = flow {
        val docRef = db.collection("users").document(uid)
        val cached = runCatching { docRef.get(Source.CACHE).await().toObject(UserAccountDoc::class.java) }.getOrNull()
        if (cached != null) emit(cached)
        while (true) {
            runCatching {
                emit(docRef.get(Source.SERVER).await().toObject(UserAccountDoc::class.java))
            }
            delay(CloudScaleManager.jitteredIntervalMs(CloudScaleManager.TTL_DIRECT_MESSAGES_MS))
        }
    }

    /**
     * One-shot cache-first + server role check on sign-in (instead of holding 1,000,000 idle
     * WebSocket listeners on `admins/{uid}` for non-admin users).
     */
    fun observeMyAdminRecord(uid: String): Flow<AdminRoleDoc?> = flow {
        val docRef = db.collection("admins").document(uid)
        val cached = runCatching { docRef.get(Source.CACHE).await().toObject(AdminRoleDoc::class.java) }.getOrNull()
        if (cached != null) emit(cached)
        val server = runCatching { docRef.get(Source.SERVER).await().toObject(AdminRoleDoc::class.java) }.getOrNull()
        emit(server)
    }

    // -------------------------------------------------------------------------
    // Live Global App Config (App Name, Theme, Founder Profile, Contact, Flags)
    // -------------------------------------------------------------------------

    private fun readPersistedGlobalGateConfig(): GlobalAppConfigDoc? = runCatching {
        val raw = globalGatePrefs.getString("gate_json", null) ?: return null
        val obj = JSONObject(raw)
        val defaults = GlobalAppConfigDoc()
        defaults.copy(
            maintenanceMode = obj.optBoolean("maintenanceMode", false),
            maintenanceMessageAr = obj.optString("maintenanceMessageAr", defaults.maintenanceMessageAr),
            maintenanceMessageEn = obj.optString("maintenanceMessageEn", defaults.maintenanceMessageEn),
            minSupportedVersion = obj.optString("minSupportedVersion", defaults.minSupportedVersion),
            forceUpdateEnabled = obj.optBoolean("forceUpdateEnabled", false),
            updateChannelUrl = obj.optString("updateChannelUrl", defaults.updateChannelUrl),
            updateMessageAr = obj.optString("updateMessageAr", defaults.updateMessageAr),
            updateMessageEn = obj.optString("updateMessageEn", defaults.updateMessageEn),
            launcherIconPreset = obj.optString("launcherIconPreset", defaults.launcherIconPreset),
            launchSplashAnimationStyle = obj.optString("launchSplashAnimationStyle", defaults.launchSplashAnimationStyle),
            updatedBy = obj.optString("updatedBy", "")
        )
    }.getOrNull()

    private fun writePersistedGlobalGateConfig(config: GlobalAppConfigDoc) {
        runCatching {
            val obj = JSONObject().apply {
                put("maintenanceMode", config.maintenanceMode)
                put("maintenanceMessageAr", config.maintenanceMessageAr)
                put("maintenanceMessageEn", config.maintenanceMessageEn)
                put("minSupportedVersion", config.minSupportedVersion)
                put("forceUpdateEnabled", config.forceUpdateEnabled)
                put("updateChannelUrl", config.updateChannelUrl)
                put("updateMessageAr", config.updateMessageAr)
                put("updateMessageEn", config.updateMessageEn)
                put("launcherIconPreset", config.launcherIconPreset)
                put("launchSplashAnimationStyle", config.launchSplashAnimationStyle)
                put("updatedBy", config.updatedBy)
            }
            globalGatePrefs.putString("gate_json", obj.toString())
        }
    }

    fun observeGlobalAppConfig(): Flow<GlobalAppConfigDoc> = merge(
        localConfigUpdates,
        flow {
            val persisted = readPersistedGlobalGateConfig()
            val docRef = db.collection("app_config").document("global")
            val cached = runCatching { docRef.get(Source.CACHE).await().toObject(GlobalAppConfigDoc::class.java) }.getOrNull()
            val initial = cached ?: persisted
            if (initial != null) emit(initial)
            while (true) {
                val server = runCatching {
                    docRef.get(Source.SERVER).await().toObject(GlobalAppConfigDoc::class.java)
                }.getOrNull()
                if (server != null) {
                    writePersistedGlobalGateConfig(server)
                    emit(server)
                } else if (initial == null) {
                    emit(GlobalAppConfigDoc())
                }
                delay(CloudScaleManager.jitteredIntervalMs(CloudScaleManager.TTL_APP_CONFIG_MS))
            }
        }
    )

    /**
     * Fetches the freshest global app config directly from Firestore server (bypassing stale local cache)
     * so updated apps and locked/maintenance states take effect instantaneously.
     */
    suspend fun fetchGlobalAppConfigFromServer(): GlobalAppConfigDoc? = try {
        val snap = db.collection("app_config").document("global")
            .get(com.google.firebase.firestore.Source.SERVER)
            .await()
        snap.toObject(GlobalAppConfigDoc::class.java)?.also { fetched ->
            writePersistedGlobalGateConfig(fetched)
        }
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
                "launcherIconPreset" to config.launcherIconPreset.trim().ifBlank { "classic_emerald" }.take(40),
                "launchSplashAnimationStyle" to config.launchSplashAnimationStyle.trim().ifBlank { "auto_icon" }.take(40),
                "seasonalEventMode" to config.seasonalEventMode.trim().ifBlank { "none" }.take(40),
                "urgentTickerEnabled" to config.urgentTickerEnabled,
                "urgentTickerAr" to config.urgentTickerAr.trim().take(280),
                "urgentTickerEn" to config.urgentTickerEn.trim().take(280),
                "featureTajweedCoachEnabled" to config.featureTajweedCoachEnabled,
                "featureVoiceClarityMeterEnabled" to config.featureVoiceClarityMeterEnabled,
                "uiShapeStyle" to config.uiShapeStyle.trim().ifBlank { "liquid_glass" }.take(40),
                "icon3dShapeStyle" to config.icon3dShapeStyle.trim().ifBlank { "emerald_gold_pack_3d" }.take(40),
                "adminThemePreset" to config.adminThemePreset.trim().ifBlank { "celestial_glass" }.take(40),
                "adminCardStyle" to config.adminCardStyle.trim().ifBlank { "glass_pill" }.take(40),
                "defaultCalcMethod" to config.defaultCalcMethod,
                "defaultReciterId" to config.defaultReciterId,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("app_config").document("global").set(payload).await()
            val savedConfig = config.copy(minSupportedVersion = normalizedMinVer, updatedBy = uid)
            writePersistedGlobalGateConfig(savedConfig)
            localConfigUpdates.tryEmit(savedConfig)
            recordAuditLog("UPDATE_GLOBAL_CONFIG", "SETTINGS", "WARNING", "Updated live global settings (icon=${config.launcherIconPreset}, season=${config.seasonalEventMode}, theme=${config.themePreset}, maintenance=${config.maintenanceMode})")
            Result.success(Unit)
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "app_config/global")
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Announcements & Notification Center
    // -------------------------------------------------------------------------

    fun observeActiveAnnouncements(): Flow<List<AppAnnouncementDoc>> = cacheFirstTtlQueryFlow(
        cacheKey = "announcements_active",
        ttlMs = CloudScaleManager.TTL_ANNOUNCEMENTS_MS,
        queryProvider = {
            db.collection("announcements")
                .whereEqualTo("active", true)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
        },
        mapper = { docs ->
            docs.mapNotNull { it.toObject(AppAnnouncementDoc::class.java) }
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    )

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
            invalidateCacheKey("announcements_active")
            recordAuditLog("PUBLISH_ANNOUNCEMENT", "SETTINGS", "INFO", "Published announcement $docId ($kind)")
            Result.success(docId)
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "announcements/$docId")
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncement(id: String): Result<Unit> = try {
        db.collection("announcements").document(id).delete().await()
        invalidateCacheKey("announcements_active")
        recordAuditLog("DELETE_ANNOUNCEMENT", "SETTINGS", "WARNING", "Deleted announcement $id")
        Result.success(Unit)
    } catch (e: Exception) {
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "announcements/$id")
        Result.failure(e)
    }

    // -------------------------------------------------------------------------
    // Islamic Content CMS (All 16 Categories + Workflow + Revisions)
    // -------------------------------------------------------------------------

    fun observePublishedCmsContent(): Flow<List<CmsContentDoc>> = cacheFirstTtlQueryFlow(
        cacheKey = "cms_published",
        ttlMs = CloudScaleManager.TTL_CMS_CONTENT_MS,
        queryProvider = {
            db.collection("cms_content")
                .whereEqualTo("status", CmsWorkflowStatus.PUBLISHED.key)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(60)
        },
        mapper = { docs -> docs.mapNotNull { it.toObject(CmsContentDoc::class.java) } }
    )

    suspend fun fetchPublishedCmsPage(
        pageSize: Int = 30,
        startAfterUpdatedAt: Timestamp? = null
    ): List<CmsContentDoc> = try {
        var q: Query = db.collection("cms_content")
            .whereEqualTo("status", CmsWorkflowStatus.PUBLISHED.key)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(pageSize.coerceIn(10, 80).toLong())
        if (startAfterUpdatedAt != null) {
            q = q.startAfter(startAfterUpdatedAt)
        }
        q.get().await().documents.mapNotNull { it.toObject(CmsContentDoc::class.java) }
    } catch (_: Exception) {
        emptyList()
    }

    fun observeAllCmsContentAdmin(): Flow<List<CmsContentDoc>> = callbackFlow {
        val reg = db.collection("cms_content")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(60)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "cms_content")
                    return@addSnapshotListener
                }
                trySend(snap?.documents?.mapNotNull { it.toObject(CmsContentDoc::class.java) }.orEmpty())
            }
        awaitClose { reg.remove() }
    }

    suspend fun fetchCmsContentPageAdmin(
        pageSize: Int = 40,
        startAfterUpdatedAt: Timestamp? = null
    ): List<CmsContentDoc> = try {
        var q: Query = db.collection("cms_content")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(pageSize.coerceIn(10, 100).toLong())
        if (startAfterUpdatedAt != null) {
            q = q.startAfter(startAfterUpdatedAt)
        }
        q.get().await().documents.mapNotNull { it.toObject(CmsContentDoc::class.java) }
    } catch (_: Exception) {
        emptyList()
    }

    fun observeCmsRevisionsAdmin(contentId: String): Flow<List<CmsRevisionDoc>> = callbackFlow {
        val reg = db.collection("cms_revisions")
            .whereEqualTo("contentId", contentId)
            .orderBy("version", Query.Direction.DESCENDING)
            .limit(30)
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
            val revId = "rev_${docId}_v${nextVersion}_${System.currentTimeMillis() % 10000}"
            val revisionPayload = mapOf(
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
            val batch = db.batch()
            batch.set(db.collection("cms_content").document(docId), payload)
            batch.set(db.collection("cms_revisions").document(revId), revisionPayload)
            batch.commit().await()

            recordAuditLog("CMS_UPSERT", "CMS", "INFO", "Saved $docId v$nextVersion [${item.category}] -> ${item.status}")
            invalidateCacheKey("cms_published")
            Result.success(docId)
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "cms_content/$docId")
            Result.failure(e)
        }
    }

    suspend fun deleteCmsContent(contentId: String): Result<Unit> = try {
        db.collection("cms_content").document(contentId).delete().await()
        invalidateCacheKey("cms_published")
        recordAuditLog("CMS_DELETE", "CMS", "WARNING", "Deleted CMS item $contentId")
        Result.success(Unit)
    } catch (e: Exception) {
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "cms_content/$contentId")
        Result.failure(e)
    }

    // -------------------------------------------------------------------------
    // User Management & RBAC (1M-User Scalable Admin Directory)
    // -------------------------------------------------------------------------

    fun observeAllUsersAdmin(): Flow<List<UserAccountDoc>> = callbackFlow {
        val reg = db.collection("users")
            .orderBy("lastActiveAt", Query.Direction.DESCENDING)
            .limit(50)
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

    /**
     * Exact server-side total user count using Firestore `count()` aggregation (1 read per 1,000 index entries),
     * enabling accurate 1,000,000+ user KPI reporting without downloading user documents.
     */
    suspend fun fetchTotalUsersCountAdmin(): Long = try {
        db.collection("users").count().get(AggregateSource.SERVER).await().count
    } catch (_: Exception) {
        -1L
    }

    /**
     * Indexed 1M-user server lookup by exact email or exact UID so Admins can locate any user
     * beyond the initial 200-user window in O(log N) time.
     */
    suspend fun searchUsersAdmin(query: String): List<UserAccountDoc> {
        val clean = query.trim()
        if (clean.isBlank()) return emptyList()
        return try {
            val results = LinkedHashMap<String, UserAccountDoc>()
            // 1. Exact email lookup (uses default single-field index on `email`)
            if (clean.contains("@")) {
                val byEmail = db.collection("users")
                    .whereEqualTo("email", clean.lowercase(Locale.US))
                    .limit(10)
                    .get()
                    .await()
                byEmail.documents.mapNotNull { it.toObject(UserAccountDoc::class.java) }
                    .forEach { results[it.uid.ifBlank { it.id }] = it }
            }
            // 2. Direct UID document lookup
            if (!clean.contains(" ") && clean.length in 6..128) {
                val byUid = db.collection("users").document(clean).get().await()
                byUid.toObject(UserAccountDoc::class.java)?.let {
                    results[it.uid.ifBlank { it.id }] = it
                }
            }
            results.values.toList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * Cursor-paginated user directory fetch for browsing across 1,000,000+ accounts.
     */
    suspend fun fetchUsersPageAdmin(
        pageSize: Int = 50,
        startAfterUid: String? = null
    ): List<UserAccountDoc> = try {
        var q: Query = db.collection("users")
            .orderBy("uid", Query.Direction.ASCENDING)
            .limit(pageSize.coerceIn(10, 200).toLong())
        if (!startAfterUid.isNullOrBlank()) {
            q = q.startAfter(startAfterUid)
        }
        q.get().await().documents.mapNotNull { it.toObject(UserAccountDoc::class.java) }
    } catch (_: Exception) {
        emptyList()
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
            val batch = db.batch()
            val userRef = db.collection("users").document(targetUid)
            val adminRef = db.collection("admins").document(targetUid)
            batch.update(
                userRef,
                mapOf(
                    "displayName" to displayName.trim().take(100),
                    "status" to status,
                    "verified" to verified,
                    "verifiedBadgeLabel" to verifiedBadgeLabel.trim().take(40),
                    "role" to role,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val adminRole = AdminRole.fromKey(role)
            if (adminRole.isPrivileged && status == "ACTIVE") {
                batch.set(
                    adminRef,
                    mapOf(
                        "uid" to targetUid,
                        "email" to targetEmail,
                        "role" to adminRole.key,
                        "permissions" to permissionsForRole(adminRole),
                        "active" to true,
                        "grantedBy" to actorUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else if (!targetEmail.equals(NoorPlatformConstants.PRIMARY_OWNER_EMAIL, ignoreCase = true)) {
                batch.delete(adminRef)
            }
            batch.commit().await()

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
            val batch = db.batch()
            batch.delete(db.collection("users").document(targetUid))
            batch.delete(db.collection("admins").document(targetUid))
            batch.commit().await()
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
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(25)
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
            .orderBy("createdAt", Query.Direction.DESCENDING)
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

    suspend fun fetchSupportTicketsPageAdmin(
        pageSize: Int = 30,
        startAfterCreatedAt: Timestamp? = null
    ): List<SupportTicketDoc> = try {
        var q: Query = db.collection("support_tickets")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(pageSize.coerceIn(10, 100).toLong())
        if (startAfterCreatedAt != null) {
            q = q.startAfter(startAfterCreatedAt)
        }
        q.get().await().documents.mapNotNull { it.toObject(SupportTicketDoc::class.java) }
    } catch (_: Exception) {
        emptyList()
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

    fun observeMyUserReports(uid: String): Flow<List<UserReportDoc>> = callbackFlow {
        if (uid.isBlank() || currentUserOrNull() == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = db.collection("user_reports")
            .whereEqualTo("reporterId", uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(25)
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

    fun observeUserReportsAdmin(): Flow<List<UserReportDoc>> = callbackFlow {
        val reg = db.collection("user_reports")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(40)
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

    suspend fun fetchUserReportsPageAdmin(
        pageSize: Int = 30,
        startAfterCreatedAt: Timestamp? = null
    ): List<UserReportDoc> = try {
        var q: Query = db.collection("user_reports")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(pageSize.coerceIn(10, 100).toLong())
        if (startAfterCreatedAt != null) {
            q = q.startAfter(startAfterCreatedAt)
        }
        q.get().await().documents.mapNotNull { it.toObject(UserReportDoc::class.java) }
    } catch (_: Exception) {
        emptyList()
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
            .limit(50)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "audit_logs")
                    return@addSnapshotListener
                }
                trySend(snap?.documents?.mapNotNull { it.toObject(AuditLogDoc::class.java) }.orEmpty())
            }
        awaitClose { reg.remove() }
    }

    suspend fun fetchAuditLogsPageAdmin(
        pageSize: Int = 40,
        startAfterCreatedAt: Timestamp? = null
    ): List<AuditLogDoc> = try {
        var q: Query = db.collection("audit_logs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(pageSize.coerceIn(10, 100).toLong())
        if (startAfterCreatedAt != null) {
            q = q.startAfter(startAfterCreatedAt)
        }
        q.get().await().documents.mapNotNull { it.toObject(AuditLogDoc::class.java) }
    } catch (_: Exception) {
        emptyList()
    }

    /**
     * High-scale sharded & batched daily analytics recorder.
     * Buffers rapid events in-memory and flushes once every 60s (or 15 events) to one of 20
     * distributed daily shards (`yyyy-MM-dd_s00`..`_s19`), avoiding Firestore's 1 write/sec single-doc limit.
     */
    suspend fun incrementDailyAnalytics(
        activeUsersDelta: Long = 0L,
        newRegDelta: Long = 0L,
        quranVersesDelta: Long = 0L,
        adhkarDelta: Long = 0L,
        audioPlaysDelta: Long = 0L,
        tasbihDelta: Long = 0L,
        section: String? = null,
        forceFlush: Boolean = false
    ) {
        if (currentUserOrNull() == null) return
        val batch = analyticsBatcher.recordAndDrainIfReady(
            baseDateKey = todayDateKey(),
            activeUsers = activeUsersDelta,
            newRegistrations = newRegDelta,
            quranVersesRead = quranVersesDelta,
            adhkarCompleted = adhkarDelta,
            audioPlays = audioPlaysDelta,
            tasbihTaps = tasbihDelta,
            sectionKey = section,
            forceFlush = forceFlush
        ) ?: return
        flushAnalyticsBatchToCloud(batch)
    }

    /**
     * Immediately flushes any buffered telemetry events (e.g., on sign-out or lifecycle pause).
     */
    suspend fun flushPendingAnalytics() {
        if (currentUserOrNull() == null) return
        val batch = analyticsBatcher.forceDrain() ?: return
        flushAnalyticsBatchToCloud(batch)
    }

    private suspend fun flushAnalyticsBatchToCloud(batch: CloudScaleManager.AnalyticsDeltaBatch) {
        val shardedKey = CloudScaleManager.buildShardedDateKey(batch.baseDateKey)
        val updates = mutableMapOf<String, Any>(
            "dateKey" to shardedKey,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (batch.activeUsers > 0) updates["activeUsers"] = FieldValue.increment(batch.activeUsers)
        if (batch.newRegistrations > 0) updates["newRegistrations"] = FieldValue.increment(batch.newRegistrations)
        if (batch.quranVersesRead > 0) updates["quranVersesRead"] = FieldValue.increment(batch.quranVersesRead)
        if (batch.adhkarCompleted > 0) updates["adhkarCompleted"] = FieldValue.increment(batch.adhkarCompleted)
        if (batch.audioPlays > 0) updates["audioPlays"] = FieldValue.increment(batch.audioPlays)
        if (batch.tasbihTaps > 0) updates["tasbihTaps"] = FieldValue.increment(batch.tasbihTaps)
        if (batch.sectionHomeHits > 0) updates["sectionHomeHits"] = FieldValue.increment(batch.sectionHomeHits)
        if (batch.sectionQuranHits > 0) updates["sectionQuranHits"] = FieldValue.increment(batch.sectionQuranHits)
        if (batch.sectionAdhkarHits > 0) updates["sectionAdhkarHits"] = FieldValue.increment(batch.sectionAdhkarHits)
        if (batch.sectionAudioHits > 0) updates["sectionAudioHits"] = FieldValue.increment(batch.sectionAudioHits)

        try {
            db.collection("analytics_daily").document(shardedKey).set(updates, SetOptions.merge()).await()
            val uid = currentUserOrNull()?.uid
            if (uid != null && (batch.quranVersesRead > 0 || batch.adhkarCompleted > 0 || batch.audioPlays > 0 || batch.tasbihTaps > 0)) {
                val userUpdates = mutableMapOf<String, Any>(
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (batch.quranVersesRead > 0) userUpdates["quranVersesRead"] = FieldValue.increment(batch.quranVersesRead)
                if (batch.adhkarCompleted > 0) userUpdates["adhkarCompleted"] = FieldValue.increment(batch.adhkarCompleted)
                if (batch.audioPlays > 0) userUpdates["audioPlays"] = FieldValue.increment(batch.audioPlays)
                if (batch.tasbihTaps > 0) userUpdates["tasbihCount"] = FieldValue.increment(batch.tasbihTaps)
                db.collection("users").document(uid).update(userUpdates).await()
            }
        } catch (_: Exception) {
            // Non-blocking telemetry
        }
    }

    /**
     * Reads up to 30 days of distributed daily shards (`yyyy-MM-dd_s00`..`_s19` + legacy `yyyy-MM-dd`)
     * and aggregates them cleanly into unified per-day totals for Admin KPI charts.
     */
    fun observeAnalyticsDailyAdmin(): Flow<List<DailyAnalyticsDoc>> = callbackFlow {
        val reg = db.collection("analytics_daily")
            .orderBy("dateKey", Query.Direction.DESCENDING)
            .limit(CloudScaleManager.ANALYTICS_SHARD_COUNT * 30L)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "analytics_daily")
                    return@addSnapshotListener
                }
                val rawDocs = snap?.documents
                    ?.mapNotNull { it.toObject(DailyAnalyticsDoc::class.java) }
                    .orEmpty()
                trySend(CloudScaleManager.aggregateShardedAnalytics(rawDocs))
            }
        awaitClose { reg.remove() }
    }

    // -------------------------------------------------------------------------
    // Administrative Advertisement Cards (Super Admin Exclusive — Zero 3P SDKs)
    // -------------------------------------------------------------------------

    fun observeEnabledAdCards(): Flow<List<AdCardDoc>> = cacheFirstTtlQueryFlow(
        cacheKey = "ad_cards_enabled",
        ttlMs = CloudScaleManager.TTL_AD_CARDS_MS,
        queryProvider = {
            db.collection("ad_cards")
                .whereEqualTo("enabled", true)
                .orderBy("displayOrder", Query.Direction.ASCENDING)
                .limit(15)
        },
        mapper = { docs ->
            docs.mapNotNull { it.toObject(AdCardDoc::class.java) }
                .sortedWith(compareBy<AdCardDoc> { it.displayOrder }.thenByDescending { it.updatedAt?.seconds ?: 0L })
        }
    )

    fun observeAllAdCardsAdmin(): Flow<List<AdCardDoc>> = callbackFlow {
        val reg = db.collection("ad_cards")
            .orderBy("displayOrder", Query.Direction.ASCENDING)
            .limit(40)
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
            invalidateCacheKey("ad_cards_enabled")
            recordAuditLog("AD_CARD_UPSERT", "ADS", "INFO", "Saved ad card $docId (${card.placement}, enabled=${card.enabled})")
            Result.success(docId)
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "ad_cards/$docId")
            Result.failure(e)
        }
    }

    suspend fun deleteAdCard(adId: String): Result<Unit> = try {
        db.collection("ad_cards").document(adId).delete().await()
        invalidateCacheKey("ad_cards_enabled")
        recordAuditLog("AD_CARD_DELETE", "ADS", "WARNING", "Deleted ad card $adId")
        Result.success(Unit)
    } catch (e: Exception) {
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "ad_cards/$adId")
        Result.failure(e)
    }

    /**
     * Session-deduplicated & 1-in-20 sampled impression counter.
     * Eliminates single-document write contention at 1,000,000+ users while preserving accurate estimated totals.
     */
    suspend fun recordAdImpression(adId: String) {
        if (currentUserOrNull() == null || adId.isBlank()) return
        val delta = adTelemetrySampler.impressionIncrementToWrite(adId)
        if (delta <= 0L) return
        try {
            db.collection("ad_cards").document(adId).update(
                mapOf(
                    "impressionsCount" to FieldValue.increment(delta),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Non-blocking sampled counter
        }
    }

    suspend fun recordAdClick(adId: String) {
        if (currentUserOrNull() == null || adId.isBlank()) return
        if (!adTelemetrySampler.shouldWriteClick(adId)) return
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

    fun observeBroadcastAndGroupMessages(): Flow<List<AdminMessageDoc>> = cacheFirstTtlQueryFlow(
        cacheKey = "admin_messages_broadcast",
        ttlMs = CloudScaleManager.TTL_BROADCAST_MESSAGES_MS,
        queryProvider = {
            db.collection("admin_messages")
                .whereEqualTo("active", true)
                .whereIn("targetType", listOf("ALL", "GROUP"))
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
        },
        mapper = { docs ->
            docs.mapNotNull { it.toObject(AdminMessageDoc::class.java) }
                .onEach { msg -> messageTargetTypeCache[msg.id] = msg.targetType }
                .filter { it.active }
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    )

    fun observeDirectMessagesForUser(uid: String): Flow<List<AdminMessageDoc>> = cacheFirstTtlQueryFlow(
        cacheKey = "admin_messages_direct_$uid",
        ttlMs = CloudScaleManager.TTL_DIRECT_MESSAGES_MS,
        queryProvider = {
            db.collection("admin_messages")
                .whereEqualTo("active", true)
                .whereEqualTo("targetUserUid", uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
        },
        mapper = { docs ->
            docs.mapNotNull { it.toObject(AdminMessageDoc::class.java) }
                .onEach { msg -> messageTargetTypeCache[msg.id] = msg.targetType }
                .filter { it.active }
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    )

    fun observeAllAdminMessagesAdmin(): Flow<List<AdminMessageDoc>> = callbackFlow {
        val reg = db.collection("admin_messages")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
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
            invalidateCacheKey("admin_messages_broadcast")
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

    /**
     * Broadcast (`ALL` / `GROUP`) read receipts are stored locally in Room only so 1,000,000 users
     * never hit the 200-UID `readByUids` array limit or write-storm a single broadcast document.
     * Direct (`USER`) messages still sync `readByUids` to Firestore cleanly.
     */
    suspend fun markAdminMessageReadCloud(
        messageId: String,
        targetTypeHint: String? = null
    ): Result<Unit> {
        val uid = currentUserOrNull()?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val resolvedType = targetTypeHint ?: messageTargetTypeCache[messageId]
        if (resolvedType != null && !CloudScaleManager.shouldWriteReadReceiptToCloud(resolvedType)) {
            return Result.success(Unit)
        }
        return try {
            if (resolvedType == null) {
                val cachedDoc = runCatching {
                    db.collection("admin_messages").document(messageId).get(Source.CACHE).await()
                }.getOrNull()
                val cachedType = cachedDoc?.getString("targetType")
                if (cachedType != null) {
                    messageTargetTypeCache[messageId] = cachedType
                    if (!CloudScaleManager.shouldWriteReadReceiptToCloud(cachedType)) {
                        return Result.success(Unit)
                    }
                }
            }
            db.collection("admin_messages").document(messageId).update(
                mapOf("readByUids" to FieldValue.arrayUnion(uid))
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "admin_messages/$messageId")
            Result.failure(e)
        }
    }

    /**
     * Marks multiple direct (`USER`) messages as read in batched commits instead of individual writes.
     */
    suspend fun markDirectMessagesReadBatch(messageIds: List<String>): Result<Unit> {
        val uid = currentUserOrNull()?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val directIds = messageIds
            .distinct()
            .filter { id ->
                id.isNotBlank() && CloudScaleManager.shouldWriteReadReceiptToCloud(messageTargetTypeCache[id])
            }
        if (directIds.isEmpty()) return Result.success(Unit)
        return try {
            directIds.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { msgId ->
                    batch.update(
                        db.collection("admin_messages").document(msgId),
                        mapOf("readByUids" to FieldValue.arrayUnion(uid))
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "admin_messages_batch")
            Result.failure(e)
        }
    }

    suspend fun deleteAdminMessage(messageId: String): Result<Unit> = try {
        db.collection("admin_messages").document(messageId).delete().await()
        invalidateCacheKey("admin_messages_broadcast")
        recordAuditLog("DELETE_ADMIN_MESSAGE", "MESSAGING", "WARNING", "Deleted admin message $messageId")
        Result.success(Unit)
    } catch (e: Exception) {
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "admin_messages/$messageId")
        Result.failure(e)
    }

    // -------------------------------------------------------------------------
    // Custom Reciters (Super Admin Reciter Studio -> Live Reciters List)
    // -------------------------------------------------------------------------

    fun observeCustomReciters(): Flow<List<CustomReciterDoc>> = cacheFirstTtlQueryFlow(
        cacheKey = "custom_reciters_active",
        ttlMs = CloudScaleManager.TTL_CUSTOM_RECITERS_MS,
        queryProvider = {
            db.collection("custom_reciters")
                .whereEqualTo("active", true)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
        },
        mapper = { docs ->
            docs.mapNotNull { it.toObject(CustomReciterDoc::class.java) }
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    )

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
            invalidateCacheKey("custom_reciters_active")
            recordAuditLog("UPSERT_CUSTOM_RECITER", "CMS", "INFO", "Published custom reciter ${doc.nameAr} ($docId)")
            Result.success(docId)
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "custom_reciters/$docId")
            Result.failure(e)
        }
    }

    suspend fun deleteCustomReciterCloud(reciterId: String): Result<Unit> = try {
        db.collection("custom_reciters").document(reciterId).delete().await()
        invalidateCacheKey("custom_reciters_active")
        recordAuditLog("DELETE_CUSTOM_RECITER", "CMS", "WARNING", "Deleted custom reciter $reciterId")
        Result.success(Unit)
    } catch (e: Exception) {
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "custom_reciters/$reciterId")
        Result.failure(e)
    }

    // -------------------------------------------------------------------------
    // Grand Islamic Competitions & Contestant Entries (Pass/Fail + Super Admin)
    // -------------------------------------------------------------------------

    fun observeActiveCompetitions(): Flow<List<CompetitionDoc>> {
        val cloudFlow: Flow<List<CompetitionDoc>> = callbackFlow {
            if (currentUserOrNull() == null) {
                trySend(emptyList())
                awaitClose { }
                return@callbackFlow
            }
            // Query only active competitions ordered server-side by updatedAt to avoid reading inactive/old items
            val reg = db.collection("competitions")
                .whereEqualTo("active", true)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(30)
                .addSnapshotListener { snap, error ->
                    if (error != null) {
                        FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "competitions")
                        return@addSnapshotListener
                    }
                    val activeDocs = snap?.documents
                        ?.mapNotNull { it.toObject(CompetitionDoc::class.java) }
                        .orEmpty()
                    if (activeDocs.isNotEmpty()) {
                        writeCachedCompetitionsToPrefs(activeDocs)
                    }
                    trySend(activeDocs)
                }
            awaitClose { reg.remove() }
        }

        return combine(
            cloudFlow,
            localCompetitionsOverride,
            localDeletedCompetitionIds
        ) { cloudList, localMap, deletedIds ->
            val merged = LinkedHashMap<String, CompetitionDoc>()
            // 1. Seed with locally published/cached items for 0ms visibility
            localMap.values.forEach { doc ->
                if (doc.id.isNotBlank() && doc.id !in deletedIds) {
                    merged[doc.id] = doc
                }
            }
            // 2. Overlay authoritative Firestore server docs (unless a fresher local write exists for same id)
            cloudList.forEach { doc ->
                if (doc.id.isNotBlank() && doc.id !in deletedIds) {
                    val existingLocal = localMap[doc.id]
                    merged[doc.id] = if (existingLocal != null && doc.updatedAt == null) existingLocal else doc
                }
            }
            merged.values
                .filter { it.active && it.titleAr.isNotBlank() }
                .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: Long.MAX_VALUE }
        }
    }

    fun observeAllCompetitionsAdmin(): Flow<List<CompetitionDoc>> {
        val cloudFlow: Flow<List<CompetitionDoc>> = callbackFlow {
            val reg = db.collection("competitions")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(40)
                .addSnapshotListener { snap, error ->
                    if (error != null) {
                        FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "competitions")
                        return@addSnapshotListener
                    }
                    val list = snap?.documents
                        ?.mapNotNull { it.toObject(CompetitionDoc::class.java) }
                        .orEmpty()
                    if (list.isNotEmpty()) {
                        writeCachedCompetitionsToPrefs(list)
                    }
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }
        return combine(cloudFlow, localCompetitionsOverride, localDeletedCompetitionIds) { cloudList, localMap, deletedIds ->
            val merged = LinkedHashMap<String, CompetitionDoc>()
            localMap.values.forEach { doc ->
                if (doc.id.isNotBlank() && doc.id !in deletedIds) merged[doc.id] = doc
            }
            cloudList.forEach { doc ->
                if (doc.id.isNotBlank() && doc.id !in deletedIds) merged[doc.id] = doc
            }
            merged.values.sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: Long.MAX_VALUE }
        }
    }

    suspend fun saveCompetitionAdmin(doc: CompetitionDoc): Result<String> {
        val uid = currentUserOrNull()?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        val docId = doc.id.ifBlank { "comp_${UUID.randomUUID().toString().take(10)}" }
        val allowedCategories = setOf("QURAN", "HADITH", "FIQH_AQEEDAH", "SEERAH_HISTORY", "MIXED_SCHOLARS")
        val allowedDifficulties = setOf("HARD", "EXPERT", "SCHOLAR")
        val cleanCategory = doc.category.uppercase(Locale.US).let { if (it in allowedCategories) it else "MIXED_SCHOLARS" }
        val cleanDifficulty = doc.difficulty.uppercase(Locale.US).let { if (it in allowedDifficulties) it else "SCHOLAR" }
        val cleanTitleAr = doc.titleAr.trim().take(180)
        if (cleanTitleAr.length < 2) {
            return Result.failure(IllegalArgumentException("عنوان المسابقة مطلوب (حرفان على الأقل)"))
        }
        val cleanWinnersCount = doc.winnersCount.coerceIn(1, 20)
        val cleanRankRewards = doc.rankRewards
            .take(cleanWinnersCount)
            .map { it.trim().take(180) }
            .filter { it.isNotBlank() }
        val primaryPrizeAr = doc.prizeAr.trim().ifBlank {
            cleanRankRewards.firstOrNull().orEmpty()
        }.take(200)
        val cleanDoc = doc.copy(
            id = docId,
            titleAr = cleanTitleAr,
            titleEn = doc.titleEn.trim().ifBlank { cleanTitleAr }.take(180),
            subtitleAr = doc.subtitleAr.trim().take(350),
            subtitleEn = doc.subtitleEn.trim().take(350),
            prizeAr = primaryPrizeAr,
            prizeEn = doc.prizeEn.trim().ifBlank { primaryPrizeAr }.take(200),
            winnersCount = cleanWinnersCount,
            rankRewards = cleanRankRewards,
            category = cleanCategory,
            difficulty = cleanDifficulty,
            questionCount = doc.questionCount.coerceIn(5, 40),
            passThreshold = doc.passThreshold.coerceIn(50, 100),
            secondsPerQuestion = doc.secondsPerQuestion.coerceIn(10, 120),
            maxHearts = doc.maxHearts.coerceIn(1, 5),
            createdBy = doc.createdBy.ifBlank { uid }
        )

        // Immediately broadcast locally so HomeScreen & QuizScreen show the published competition at 0ms
        localDeletedCompetitionIds.value = localDeletedCompetitionIds.value - docId
        val updatedLocal = localCompetitionsOverride.value.toMutableMap().apply { put(docId, cleanDoc) }
        localCompetitionsOverride.value = updatedLocal
        writeCachedCompetitionsToPrefs(updatedLocal.values)

        return try {
            val payload = mapOf(
                "titleAr" to cleanDoc.titleAr,
                "titleEn" to cleanDoc.titleEn,
                "subtitleAr" to cleanDoc.subtitleAr,
                "subtitleEn" to cleanDoc.subtitleEn,
                "prizeAr" to cleanDoc.prizeAr,
                "prizeEn" to cleanDoc.prizeEn,
                "winnersCount" to cleanDoc.winnersCount,
                "rankRewards" to cleanDoc.rankRewards,
                "category" to cleanDoc.category,
                "difficulty" to cleanDoc.difficulty,
                "questionCount" to cleanDoc.questionCount,
                "passThreshold" to cleanDoc.passThreshold,
                "secondsPerQuestion" to cleanDoc.secondsPerQuestion,
                "maxHearts" to cleanDoc.maxHearts,
                "active" to cleanDoc.active,
                "createdBy" to cleanDoc.createdBy,
                "createdAt" to (doc.createdAt ?: FieldValue.serverTimestamp()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("competitions").document(docId).set(payload).await()
            recordAuditLog(
                "COMPETITION_UPSERT",
                "COMPETITIONS",
                "INFO",
                "Saved competition $docId ($cleanTitleAr, pass=${cleanDoc.passThreshold}%, winners=${cleanDoc.winnersCount})"
            )
            Result.success(docId)
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "competitions/$docId")
            Result.failure(e)
        }
    }

    suspend fun deleteCompetitionAdmin(competitionId: String): Result<Unit> {
        localDeletedCompetitionIds.value = localDeletedCompetitionIds.value + competitionId
        val updatedLocal = localCompetitionsOverride.value.toMutableMap().apply { remove(competitionId) }
        localCompetitionsOverride.value = updatedLocal
        writeCachedCompetitionsToPrefs(updatedLocal.values)
        return try {
            db.collection("competitions").document(competitionId).delete().await()
            recordAuditLog("COMPETITION_DELETE", "COMPETITIONS", "WARNING", "Deleted competition $competitionId")
            Result.success(Unit)
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "competitions/$competitionId")
            Result.failure(e)
        }
    }

    suspend fun submitCompetitionEntry(entry: CompetitionEntryDoc): Result<String> {
        val user = currentUserOrNull() ?: return Result.failure(IllegalStateException("يرجى تسجيل الدخول بحساب Google لتسجيل نتيجتك في لوحة المسابقات"))
        val docId = "cent_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val allowedCategories = setOf("QURAN", "HADITH", "FIQH_AQEEDAH", "SEERAH_HISTORY", "MIXED_SCHOLARS")
        val allowedDifficulties = setOf("HARD", "EXPERT", "SCHOLAR")
        val safeCategory = entry.category.uppercase(Locale.US).let { if (it in allowedCategories) it else "MIXED_SCHOLARS" }
        val safeDifficulty = entry.difficulty.uppercase(Locale.US).let { if (it in allowedDifficulties) it else "HARD" }
        val safeTotal = entry.totalQuestions.coerceIn(1, 40)
        val safeCorrect = entry.correctCount.coerceIn(0, safeTotal)
        val safeScore = entry.scorePercent.coerceIn(0, 100)
        val safeStatus = if (entry.resultStatus.equals("PASSED", ignoreCase = true)) "PASSED" else "FAILED"
        val safeName = entry.contestantName.trim().ifBlank { user.displayName ?: "متسابق نور" }.take(100)
        val safePhone = entry.phoneNumber.trim().take(32)
        val safeEmail = entry.contestantEmail.trim().ifBlank { user.email ?: "" }.take(254)
        if (safePhone.length < 6) {
            return Result.failure(IllegalArgumentException("رقم الهاتف مطلوب لتسجيل المشاركة في المسابقة"))
        }
        if (safeEmail.length < 5 || !safeEmail.contains("@")) {
            return Result.failure(IllegalArgumentException("البريد الإلكتروني مطلوب لتسجيل المشاركة في المسابقة"))
        }
        return try {
            val cleanCompId = entry.competitionId.trim().ifBlank { "builtin_scholars_grand" }.take(128)
            val cleanCompTitle = entry.competitionTitleAr.trim().ifBlank { "مسابقة نور الكبرى" }.take(180)
            val cleanCity = entry.city.trim().take(100)
            val cleanGrade = entry.gradeLabelAr.trim().ifBlank { if (safeStatus == "PASSED") "ناجح" else "راسب" }.take(80)
            val cleanDuration = entry.durationSeconds.coerceIn(0, 7200)
            val cleanPoints = entry.pointsEarned.coerceIn(0, 50000)

            val payload = mapOf(
                "userId" to user.uid,
                "contestantName" to safeName,
                "phoneNumber" to safePhone,
                "contestantEmail" to safeEmail,
                "city" to cleanCity,
                "competitionId" to cleanCompId,
                "competitionTitleAr" to cleanCompTitle,
                "category" to safeCategory,
                "difficulty" to safeDifficulty,
                "scorePercent" to safeScore,
                "correctCount" to safeCorrect,
                "totalQuestions" to safeTotal,
                "passThreshold" to entry.passThreshold.coerceIn(50, 100),
                "resultStatus" to safeStatus,
                "gradeLabelAr" to cleanGrade,
                "durationSeconds" to cleanDuration,
                "pointsEarned" to cleanPoints,
                "adminAwardStatus" to "PENDING",
                "awardRank" to 0,
                "awardRewardText" to "",
                "adminNote" to "",
                "submittedAt" to FieldValue.serverTimestamp()
            )
            val batch = db.batch()
            batch.set(db.collection("competition_entries").document(docId), payload)
            if (safeStatus == "PASSED") {
                val leaderboardPayload = mapOf(
                    "competitionId" to cleanCompId,
                    "competitionTitleAr" to cleanCompTitle,
                    "category" to safeCategory,
                    "difficulty" to safeDifficulty,
                    "contestantName" to safeName,
                    "city" to cleanCity,
                    "scorePercent" to safeScore,
                    "pointsEarned" to cleanPoints,
                    "durationSeconds" to cleanDuration,
                    "gradeLabelAr" to cleanGrade,
                    "resultStatus" to "PASSED",
                    "adminAwardStatus" to "PENDING",
                    "awardRank" to 0,
                    "awardRewardText" to "",
                    "submittedAt" to FieldValue.serverTimestamp()
                )
                batch.set(db.collection("competition_leaderboard").document(docId), leaderboardPayload)
            }
            batch.commit().await()
            Result.success(docId)
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, "competition_entries/$docId")
            Result.failure(e)
        }
    }

    fun observeCompetitionLeaderboard(limitCount: Long = 50): Flow<List<CompetitionEntryDoc>> = callbackFlow {
        if (currentUserOrNull() == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = db.collection("competition_leaderboard")
            .orderBy("pointsEarned", Query.Direction.DESCENDING)
            .limit(limitCount.coerceIn(1, 50))
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "competition_leaderboard")
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(CompetitionLeaderboardDoc::class.java)?.toEntryProjection() }
                    ?.sortedWith(
                        compareByDescending<CompetitionEntryDoc> { it.adminAwardStatus == "WINNER" }
                            .thenBy { if (it.awardRank > 0) it.awardRank else 999 }
                            .thenByDescending { it.pointsEarned }
                            .thenByDescending { it.scorePercent }
                            .thenBy { it.durationSeconds }
                    )
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeMyCompetitionEntries(uid: String): Flow<List<CompetitionEntryDoc>> = callbackFlow {
        if (uid.isBlank() || currentUserOrNull() == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = db.collection("competition_entries")
            .whereEqualTo("userId", uid)
            .orderBy("submittedAt", Query.Direction.DESCENDING)
            .limit(30)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "competition_entries")
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(CompetitionEntryDoc::class.java) }
                    ?.sortedByDescending { it.submittedAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAllCompetitionEntriesAdmin(): Flow<List<CompetitionEntryDoc>> = callbackFlow {
        val reg = db.collection("competition_entries")
            .orderBy("submittedAt", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "competition_entries")
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(CompetitionEntryDoc::class.java) }
                    ?.sortedByDescending { it.submittedAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun fetchCompetitionEntriesPageAdmin(
        pageSize: Int = 30,
        startAfterSubmittedAt: Timestamp? = null
    ): List<CompetitionEntryDoc> = try {
        var q: Query = db.collection("competition_entries")
            .orderBy("submittedAt", Query.Direction.DESCENDING)
            .limit(pageSize.coerceIn(10, 100).toLong())
        if (startAfterSubmittedAt != null) {
            q = q.startAfter(startAfterSubmittedAt)
        }
        q.get().await().documents.mapNotNull { it.toObject(CompetitionEntryDoc::class.java) }
    } catch (_: Exception) {
        emptyList()
    }

    suspend fun reviewCompetitionEntryAdmin(
        entryId: String,
        awardStatus: String,
        adminNote: String,
        awardRank: Int = 0,
        awardRewardText: String = ""
    ): Result<Unit> {
        val allowedStatuses = setOf("PENDING", "APPROVED", "WINNER", "DISQUALIFIED")
        val cleanStatus = awardStatus.uppercase(Locale.US).let { if (it in allowedStatuses) it else "PENDING" }
        val cleanRank = if (cleanStatus == "WINNER") awardRank.coerceIn(1, 20) else 0
        val cleanReward = if (cleanStatus == "WINNER") awardRewardText.trim().take(300) else ""
        return try {
            val entryRef = db.collection("competition_entries").document(entryId)
            val leaderboardRef = db.collection("competition_leaderboard").document(entryId)
            val existing = entryRef.get().await().toObject(CompetitionEntryDoc::class.java)
            val batch = db.batch()
            batch.update(
                entryRef,
                mapOf(
                    "adminAwardStatus" to cleanStatus,
                    "awardRank" to cleanRank,
                    "awardRewardText" to cleanReward,
                    "adminNote" to adminNote.trim().take(500),
                    "reviewedAt" to FieldValue.serverTimestamp()
                )
            )
            if (cleanStatus == "DISQUALIFIED" || existing?.resultStatus != "PASSED") {
                batch.delete(leaderboardRef)
            } else {
                val lbPayload = mutableMapOf<String, Any>(
                    "competitionId" to existing.competitionId.ifBlank { "builtin_scholars_grand" },
                    "competitionTitleAr" to existing.competitionTitleAr.ifBlank { "مسابقة نور الكبرى" },
                    "category" to existing.category.ifBlank { "MIXED_SCHOLARS" },
                    "difficulty" to existing.difficulty.ifBlank { "HARD" },
                    "contestantName" to existing.contestantName.ifBlank { "متسابق نور" },
                    "city" to existing.city,
                    "scorePercent" to existing.scorePercent.coerceIn(0, 100),
                    "pointsEarned" to existing.pointsEarned.coerceIn(0, 50000),
                    "durationSeconds" to existing.durationSeconds.coerceIn(0, 7200),
                    "gradeLabelAr" to existing.gradeLabelAr.ifBlank { "ناجح" },
                    "resultStatus" to "PASSED",
                    "adminAwardStatus" to cleanStatus,
                    "awardRank" to cleanRank,
                    "awardRewardText" to cleanReward,
                    "submittedAt" to (existing.submittedAt ?: FieldValue.serverTimestamp()),
                    "reviewedAt" to FieldValue.serverTimestamp()
                )
                batch.set(leaderboardRef, lbPayload, SetOptions.merge())
            }
            batch.commit().await()
            recordAuditLog(
                "COMPETITION_ENTRY_REVIEW",
                "COMPETITIONS",
                if (cleanStatus == "WINNER") "INFO" else "WARNING",
                "Reviewed entry $entryId -> $cleanStatus (rank=$cleanRank)"
            )
            Result.success(Unit)
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "competition_entries/$entryId")
            Result.failure(e)
        }
    }

    suspend fun deleteCompetitionEntryAdmin(entryId: String): Result<Unit> = try {
        val batch = db.batch()
        batch.delete(db.collection("competition_entries").document(entryId))
        batch.delete(db.collection("competition_leaderboard").document(entryId))
        batch.commit().await()
        recordAuditLog("COMPETITION_ENTRY_DELETE", "COMPETITIONS", "WARNING", "Deleted competition entry $entryId")
        Result.success(Unit)
    } catch (e: Exception) {
        FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "competition_entries/$entryId")
        Result.failure(e)
    }

    // -------------------------------------------------------------------------
    // Shared Family & Friends Live Khatm Rooms (30-Juz Collaborative Quran Khatm)
    // -------------------------------------------------------------------------

    suspend fun createSharedKhatmRoom(
        titleAr: String,
        dedicationAr: String
    ): Result<SharedKhatmRoomDoc> {
        val user = currentUserOrNull()
            ?: return Result.failure(IllegalStateException("يرجى تسجيل الدخول بحساب Google لإنشاء غرفة ختمة جماعية"))
        val cleanTitle = titleAr.trim().ifBlank { "ختمة العائلة المباركة" }.take(120)
        val cleanDedication = dedicationAr.trim().take(240)
        val creatorName = user.displayName?.trim()?.take(80)
            ?.ifBlank { user.email?.substringBefore("@") ?: "منشئ الختمة" }
            ?: "منشئ الختمة"
        val inviteCode = SharedKhatmRoomDoc.generateInviteCode()
        val docId = inviteCode
        return try {
            val payload = mapOf(
                "inviteCode" to inviteCode,
                "titleAr" to cleanTitle,
                "dedicationAr" to cleanDedication,
                "creatorUid" to user.uid,
                "creatorName" to creatorName,
                "juzStatus" to emptyMap<String, String>(),
                "juzHolderUid" to emptyMap<String, String>(),
                "juzHolderName" to emptyMap<String, String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("khatm_rooms").document(docId).set(payload).await()
            Result.success(
                SharedKhatmRoomDoc(
                    id = docId,
                    inviteCode = inviteCode,
                    titleAr = cleanTitle,
                    dedicationAr = cleanDedication,
                    creatorUid = user.uid,
                    creatorName = creatorName
                )
            )
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, "khatm_rooms/$docId")
            Result.failure(e)
        }
    }

    fun observeSharedKhatmRoom(inviteCodeRaw: String): Flow<SharedKhatmRoomDoc?> = callbackFlow {
        val code = SharedKhatmRoomDoc.normalizeInviteCode(inviteCodeRaw)
        if (code.length < 4 || currentUserOrNull() == null) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val reg = db.collection("khatm_rooms").document(code)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.GET, "khatm_rooms/$code")
                    trySend(null)
                    return@addSnapshotListener
                }
                val doc = snap?.takeIf { it.exists() }?.toObject(SharedKhatmRoomDoc::class.java)
                trySend(doc)
            }
        awaitClose { reg.remove() }
    }

    fun observeMyCreatedKhatmRooms(uid: String): Flow<List<SharedKhatmRoomDoc>> = callbackFlow {
        if (uid.isBlank() || currentUserOrNull() == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val reg = db.collection("khatm_rooms")
            .whereEqualTo("creatorUid", uid)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(20)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "khatm_rooms")
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(SharedKhatmRoomDoc::class.java) }
                    ?.sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun fetchSharedKhatmRoomOnce(inviteCodeRaw: String): Result<SharedKhatmRoomDoc?> {
        val code = SharedKhatmRoomDoc.normalizeInviteCode(inviteCodeRaw)
        if (code.length < 4) return Result.failure(IllegalArgumentException("كود الغرفة غير صالح"))
        if (currentUserOrNull() == null) {
            return Result.failure(IllegalStateException("يرجى تسجيل الدخول بحساب Google للانضمام لغرفة الختمة"))
        }
        return try {
            val snap = db.collection("khatm_rooms").document(code).get().await()
            Result.success(snap.takeIf { it.exists() }?.toObject(SharedKhatmRoomDoc::class.java))
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.GET, "khatm_rooms/$code")
            Result.failure(e)
        }
    }

    suspend fun updateSharedKhatmJuz(
        room: SharedKhatmRoomDoc,
        juzNumber: Int,
        newStatus: String
    ): Result<Unit> {
        val user = currentUserOrNull()
            ?: return Result.failure(IllegalStateException("يرجى تسجيل الدخول بحساب Google لتحديث الجزء"))
        if (juzNumber !in 1..30) return Result.failure(IllegalArgumentException("رقم الجزء غير صالح"))
        val safeStatus = when (newStatus.uppercase(Locale.US)) {
            "CLAIMED", "COMPLETED", "OPEN" -> newStatus.uppercase(Locale.US)
            else -> "OPEN"
        }
        val key = juzNumber.toString()
        val holderName = user.displayName?.trim()?.take(60)
            ?.ifBlank { user.email?.substringBefore("@") ?: "مشارك" }
            ?: "مشارك"

        val nextStatus = room.juzStatus.toMutableMap()
        val nextHolderUid = room.juzHolderUid.toMutableMap()
        val nextHolderName = room.juzHolderName.toMutableMap()

        if (safeStatus == "OPEN") {
            nextStatus.remove(key)
            nextHolderUid.remove(key)
            nextHolderName.remove(key)
        } else {
            nextStatus[key] = safeStatus
            nextHolderUid[key] = user.uid
            nextHolderName[key] = holderName
        }

        val docId = room.id.ifBlank { room.inviteCode }
        return try {
            db.collection("khatm_rooms").document(docId).update(
                mapOf(
                    "juzStatus" to nextStatus,
                    "juzHolderUid" to nextHolderUid,
                    "juzHolderName" to nextHolderName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "khatm_rooms/$docId")
            Result.failure(e)
        }
    }

    suspend fun deleteSharedKhatmRoom(roomId: String): Result<Unit> {
        if (currentUserOrNull() == null) {
            return Result.failure(IllegalStateException("يرجى تسجيل الدخول أولاً"))
        }
        return try {
            db.collection("khatm_rooms").document(roomId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "khatm_rooms/$roomId")
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Worship Streak Cloud Sync (Duolingo-style Prayer & Sunnah Flame)
    // Strictly private per user under /users/{uid}/worship_streak/state
    // -------------------------------------------------------------------------

    suspend fun saveWorshipStreak(doc: WorshipStreakCloudDoc): Result<Unit> {
        val user = currentUserOrNull() ?: return Result.failure(IllegalStateException("Not authenticated"))
        val safeDays = doc.recentPrayerDays.entries
            .filter { it.key.length in 8..16 && WorshipStreakCalculator.parseDayNoonMillis(it.key) != null }
            .sortedByDescending { it.key }
            .take(366)
            .associate { (k, v) -> k to v.coerceIn(0, 31) }

        val payload = mapOf(
            "userId" to user.uid,
            "currentPrayerStreak" to doc.currentPrayerStreak.coerceIn(0, 100_000),
            "bestPrayerStreak" to doc.bestPrayerStreak.coerceIn(0, 100_000),
            "lastPrayerActiveDay" to doc.lastPrayerActiveDay.take(16),
            "sunnahDayKey" to doc.sunnahDayKey.take(16),
            "sunnahCompletedMask" to doc.sunnahCompletedMask.coerceIn(0, 31),
            "sunnahStreakDays" to doc.sunnahStreakDays.coerceIn(0, 100_000),
            "sunnahBestStreakDays" to doc.sunnahBestStreakDays.coerceIn(0, 100_000),
            "sunnahLifetimeActs" to doc.sunnahLifetimeActs.coerceIn(0, 1_000_000),
            "sunnahLastFullDay" to doc.sunnahLastFullDay.take(16),
            "recentPrayerDays" to safeDays,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val path = "users/${user.uid}/worship_streak/state"
        return try {
            db.collection("users")
                .document(user.uid)
                .collection("worship_streak")
                .document("state")
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchWorshipStreak(): Result<WorshipStreakCloudDoc?> {
        val user = currentUserOrNull() ?: return Result.failure(IllegalStateException("Not authenticated"))
        val docRef = db.collection("users")
            .document(user.uid)
            .collection("worship_streak")
            .document("state")
        val path = "users/${user.uid}/worship_streak/state"
        return try {
            val snap = try {
                docRef.get(Source.SERVER).await()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                docRef.get(Source.CACHE).await()
            }
            if (!snap.exists()) {
                return Result.success(null)
            }
            val rawDays = snap.get("recentPrayerDays") as? Map<*, *>
            val parsedDays = buildMap<String, Int> {
                rawDays?.forEach { (k, v) ->
                    val key = k as? String ?: return@forEach
                    val mask = (v as? Number)?.toInt()?.coerceIn(0, 31) ?: return@forEach
                    if (key.length in 8..16 && WorshipStreakCalculator.parseDayNoonMillis(key) != null) {
                        put(key, mask)
                    }
                }
            }
            Result.success(
                WorshipStreakCloudDoc(
                    userId = snap.getString("userId").orEmpty().ifBlank { user.uid },
                    currentPrayerStreak = (snap.getLong("currentPrayerStreak") ?: 0L).toInt().coerceIn(0, 100_000),
                    bestPrayerStreak = (snap.getLong("bestPrayerStreak") ?: 0L).toInt().coerceIn(0, 100_000),
                    lastPrayerActiveDay = snap.getString("lastPrayerActiveDay").orEmpty().take(16),
                    sunnahDayKey = snap.getString("sunnahDayKey").orEmpty().take(16),
                    sunnahCompletedMask = (snap.getLong("sunnahCompletedMask") ?: 0L).toInt().coerceIn(0, 31),
                    sunnahStreakDays = (snap.getLong("sunnahStreakDays") ?: 0L).toInt().coerceIn(0, 100_000),
                    sunnahBestStreakDays = (snap.getLong("sunnahBestStreakDays") ?: 0L).toInt().coerceIn(0, 100_000),
                    sunnahLifetimeActs = (snap.getLong("sunnahLifetimeActs") ?: 0L).toInt().coerceIn(0, 1_000_000),
                    sunnahLastFullDay = snap.getString("sunnahLastFullDay").orEmpty().take(16),
                    recentPrayerDays = parsedDays,
                    updatedAt = snap.getTimestamp("updatedAt")
                )
            )
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }
}
