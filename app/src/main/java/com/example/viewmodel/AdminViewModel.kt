package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.NoorApplication
import com.example.data.cloud.AdCardDoc
import com.example.data.cloud.AdPlacement
import com.example.data.cloud.AdminMessageDoc
import com.example.data.cloud.AdminRole
import com.example.data.cloud.AdminSecurityRateLimiter
import com.example.data.cloud.AppAnnouncementDoc
import com.example.data.cloud.AuditLogDoc
import com.example.data.cloud.CmsContentCategory
import com.example.data.cloud.CmsContentDoc
import com.example.data.cloud.CmsRevisionDoc
import com.example.data.cloud.CmsWorkflowStatus
import com.example.data.cloud.CompetitionDoc
import com.example.data.cloud.CompetitionEntryDoc
import com.example.data.cloud.DailyAnalyticsDoc
import com.example.data.cloud.FirebaseAuthHelper
import com.example.data.cloud.GlobalAppConfigDoc
import com.example.data.cloud.NoorCloudRepository
import com.example.data.cloud.NoorPlatformConstants
import com.example.data.cloud.NoorSecurityValidators
import com.example.data.cloud.SupportTicketDoc
import com.example.data.cloud.UserAccountDoc
import com.example.data.cloud.UserReportDoc
import com.example.data.local.catalog.AdhkarCatalog
import com.example.data.local.catalog.IslamicVideoItem
import com.example.data.local.db.AdminAdCardEntity
import com.example.data.local.db.AdminMessageEntity
import com.example.data.local.db.BackupSnapshotEntity
import com.example.data.local.db.SystemErrorLogEntity
import android.net.Uri
import com.example.audio.AudioPlaybackState
import com.example.audio.QuranAudioPlayer
import com.example.data.cloud.CustomReciterDoc
import com.example.data.quran.CustomReciterItem
import com.example.data.quran.CustomReciterRepository
import com.example.data.quran.IslamicVideoRepository
import com.example.data.repository.EcosystemRepository
import com.example.data.repository.NoorRepository
import com.example.domain.model.AdhkarCategory
import com.example.domain.model.DhikrItem
import com.example.domain.verification.AdhkarVerificationEngine
import com.example.domain.verification.AdhkarVerificationReport
import com.google.firebase.auth.FirebaseAuth
import java.util.UUID
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AdminDashboardKpis(
    val totalUsers: Int = 0,
    val activeUsers: Int = 0,
    val suspendedUsers: Int = 0,
    val verifiedUsers: Int = 0,
    val dailyActiveUsers: Long = 0L,
    val monthlyActiveUsers: Long = 0L,
    val newRegistrationsToday: Long = 0L,
    val totalCmsItems: Int = 0,
    val publishedCmsItems: Int = 0,
    val draftCmsItems: Int = 0,
    val openSupportTickets: Int = 0,
    val pendingUserReports: Int = 0,
    val totalQuranVersesRead: Long = 0L,
    val totalAdhkarCompleted: Long = 0L,
    val totalAudioPlays: Long = 0L,
    val totalTasbihTaps: Long = 0L,
    val sectionHits: Map<String, Long> = emptyMap(),
    val systemHealthScore: Int = 100,
    val khatmPlansCount: Int = 0,
    val completedKhatmCount: Int = 0,
    val fastingDaysCount: Int = 0,
    val hifzSessionsCount: Int = 0,
    val weakVersesCount: Int = 0,
    val activeAdsCount: Int = 0,
    val totalAdImpressions: Long = 0L,
    val totalAdClicks: Long = 0L,
    val totalAdminMessagesSent: Int = 0,
    val systemErrorCount: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class AdminViewModel(application: Application) : AndroidViewModel(application) {

    private val localRepo: NoorRepository = (application as NoorApplication).repository
    private val ecosystemRepo: EcosystemRepository = (application as NoorApplication).ecosystemRepository
    private val cloudRepo: NoorCloudRepository = (application as NoorApplication).cloudRepository
    private val videoRepo: IslamicVideoRepository = (application as NoorApplication).islamicVideoRepository
    private val customReciterRepo: CustomReciterRepository = (application as NoorApplication).customReciterRepository
    private val quranAudioPlayer: QuranAudioPlayer = (application as NoorApplication).quranAudioPlayer

    val publishedVideos: StateFlow<List<IslamicVideoItem>> = videoRepo.publishedVideos
    val audioState: StateFlow<AudioPlaybackState> = quranAudioPlayer.state
    val approvedAiKnowledgeCount: StateFlow<Int> = ecosystemRepo.approvedAiKnowledge
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val rateLimiter = AdminSecurityRateLimiter()

    private val _currentRole = MutableStateFlow(AdminRole.USER)
    val currentRole: StateFlow<AdminRole> = _currentRole.asStateFlow()

    private val _isPrivilegedUnlocked = MutableStateFlow(false)
    val isPrivilegedUnlocked: StateFlow<Boolean> = _isPrivilegedUnlocked.asStateFlow()

    private val _adminFeedback = MutableStateFlow<String?>(null)
    val adminFeedback: StateFlow<String?> = _adminFeedback.asStateFlow()

    private val _storageMetrics = MutableStateFlow(NoorRepository.StorageMetrics())
    val storageMetrics: StateFlow<NoorRepository.StorageMetrics> = _storageMetrics.asStateFlow()

    private val _selectedRevisionContentId = MutableStateFlow<String?>(null)

    private val isAuthorizedStream: StateFlow<Boolean> = _currentRole
        .map { it.isPrivileged }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _serverTotalUsersCount = MutableStateFlow<Long>(-1L)
    val serverTotalUsersCount: StateFlow<Long> = _serverTotalUsersCount.asStateFlow()

    private val _searchedUsers = MutableStateFlow<List<UserAccountDoc>>(emptyList())
    val searchedUsers: StateFlow<List<UserAccountDoc>> = _searchedUsers.asStateFlow()

    private val _pagedUsers = MutableStateFlow<List<UserAccountDoc>>(emptyList())

    private val observedUsers: StateFlow<List<UserAccountDoc>> = isAuthorizedStream
        .flatMapLatest { ok -> if (ok) cloudRepo.observeAllUsersAdmin() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allUsers: StateFlow<List<UserAccountDoc>> = combine(
        observedUsers,
        _pagedUsers,
        _searchedUsers
    ) { live, paged, searched ->
        if (paged.isEmpty() && searched.isEmpty()) {
            live
        } else {
            val merged = LinkedHashMap<String, UserAccountDoc>()
            live.forEach { merged[it.uid.ifBlank { it.id }] = it }
            paged.forEach { merged[it.uid.ifBlank { it.id }] = it }
            searched.forEach { merged[it.uid.ifBlank { it.id }] = it }
            merged.values.sortedByDescending { it.lastActiveAt?.seconds ?: 0L }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _pagedCmsContent = MutableStateFlow<List<CmsContentDoc>>(emptyList())
    private val observedCmsContent: StateFlow<List<CmsContentDoc>> = isAuthorizedStream
        .flatMapLatest { ok -> if (ok) cloudRepo.observeAllCmsContentAdmin() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCmsContent: StateFlow<List<CmsContentDoc>> = combine(
        observedCmsContent,
        _pagedCmsContent
    ) { live, paged ->
        if (paged.isEmpty()) live else (live + paged).distinctBy { it.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAnnouncements: StateFlow<List<AppAnnouncementDoc>> = isAuthorizedStream
        .flatMapLatest { ok -> if (ok) cloudRepo.observeAllAnnouncementsAdmin() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _pagedSupportTickets = MutableStateFlow<List<SupportTicketDoc>>(emptyList())
    private val observedSupportTickets: StateFlow<List<SupportTicketDoc>> = isAuthorizedStream
        .flatMapLatest { ok -> if (ok) cloudRepo.observeAllSupportTicketsAdmin() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSupportTickets: StateFlow<List<SupportTicketDoc>> = combine(
        observedSupportTickets,
        _pagedSupportTickets
    ) { live, paged ->
        if (paged.isEmpty()) live else (live + paged).distinctBy { it.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _pagedUserReports = MutableStateFlow<List<UserReportDoc>>(emptyList())
    private val observedUserReports: StateFlow<List<UserReportDoc>> = isAuthorizedStream
        .flatMapLatest { ok -> if (ok) cloudRepo.observeUserReportsAdmin() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allUserReports: StateFlow<List<UserReportDoc>> = combine(
        observedUserReports,
        _pagedUserReports
    ) { live, paged ->
        if (paged.isEmpty()) live else (live + paged).distinctBy { it.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _pagedAuditLogs = MutableStateFlow<List<AuditLogDoc>>(emptyList())
    private val observedAuditLogs: StateFlow<List<AuditLogDoc>> = isAuthorizedStream
        .flatMapLatest { ok -> if (ok) cloudRepo.observeAuditLogsAdmin() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLogDoc>> = combine(
        observedAuditLogs,
        _pagedAuditLogs
    ) { live, paged ->
        if (paged.isEmpty()) live else (live + paged).distinctBy { it.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCompetitions: StateFlow<List<CompetitionDoc>> = isAuthorizedStream
        .flatMapLatest { ok -> if (ok) cloudRepo.observeAllCompetitionsAdmin() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _pagedCompetitionEntries = MutableStateFlow<List<CompetitionEntryDoc>>(emptyList())
    private val observedCompetitionEntries: StateFlow<List<CompetitionEntryDoc>> = isAuthorizedStream
        .flatMapLatest { ok -> if (ok) cloudRepo.observeAllCompetitionEntriesAdmin() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCompetitionEntries: StateFlow<List<CompetitionEntryDoc>> = combine(
        observedCompetitionEntries,
        _pagedCompetitionEntries
    ) { live, paged ->
        if (paged.isEmpty()) live else (live + paged).distinctBy { it.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailyAnalytics: StateFlow<List<DailyAnalyticsDoc>> = isAuthorizedStream
        .flatMapLatest { ok -> if (ok) cloudRepo.observeAnalyticsDailyAdmin() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val globalConfig: StateFlow<GlobalAppConfigDoc> = isAuthorizedStream
        .flatMapLatest { ok -> if (ok) cloudRepo.observeGlobalAppConfig() else flowOf(GlobalAppConfigDoc()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GlobalAppConfigDoc())

    val selectedRevisions: StateFlow<List<CmsRevisionDoc>> = combine(
        isAuthorizedStream,
        _selectedRevisionContentId
    ) { ok, contentId -> ok to contentId }
        .flatMapLatest { (ok, contentId) ->
            if (ok && !contentId.isNullOrBlank()) cloudRepo.observeCmsRevisionsAdmin(contentId)
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val backupSnapshots: StateFlow<List<BackupSnapshotEntity>> = localRepo.backupSnapshots
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val systemErrorLogs: StateFlow<List<SystemErrorLogEntity>> = localRepo.systemErrorLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val cloudCustomReciters = isAuthorizedStream
        .flatMapLatest { ok -> if (ok) cloudRepo.observeCustomReciters() else flowOf(emptyList()) }

    val customReciters: StateFlow<List<CustomReciterItem>> = combine(
        customReciterRepo.reciters,
        cloudCustomReciters
    ) { localList, cloudDocs ->
        val cloudItems = cloudDocs.map { doc ->
            CustomReciterItem(
                id = doc.id,
                nameAr = doc.nameAr,
                nameEn = doc.nameEn,
                styleAr = doc.styleAr,
                styleEn = doc.styleEn,
                surahTitleAr = doc.surahTitleAr,
                surahTitleEn = doc.surahTitleEn,
                surahNumber = doc.surahNumber,
                localAudioPath = "",
                audioUrl = doc.audioUrl,
                fileName = doc.fileName,
                addedByEmail = doc.addedByEmail,
                createdAtMillis = (doc.createdAt?.seconds ?: 0L) * 1000L
            )
        }
        customReciterRepo.mergeWithCloudReciters(cloudItems)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val cloudAdCards = isAuthorizedStream
        .flatMapLatest { ok -> if (ok) cloudRepo.observeAllAdCardsAdmin() else flowOf(emptyList()) }

    val allAdCards: StateFlow<List<AdCardDoc>> = combine(
        cloudAdCards,
        ecosystemRepo.adminAdCards
    ) { cloud, local ->
        val merged = LinkedHashMap<String, AdCardDoc>()
        local.forEach { e ->
            merged[e.id] = AdCardDoc(
                id = e.id,
                titleAr = e.titleAr,
                titleEn = e.titleEn,
                descriptionAr = e.descriptionAr,
                descriptionEn = e.descriptionEn,
                imageUrl = e.imageUriOrUrl,
                destinationUrl = e.destinationUrl,
                placement = e.placement,
                enabled = e.enabled,
                startAtMillis = e.startAtMillis,
                endAtMillis = e.endAtMillis,
                displayOrder = e.displayOrder,
                impressionsCount = e.impressionsCount,
                clicksCount = e.clicksCount,
                createdBy = e.createdBy
            )
        }
        cloud.forEach { c ->
            val existing = merged[c.id]
            merged[c.id] = if (existing != null && c.imageUrl.isBlank() && existing.imageUrl.isNotBlank()) {
                c.copy(
                    imageUrl = existing.imageUrl,
                    impressionsCount = maxOf(c.impressionsCount, existing.impressionsCount),
                    clicksCount = maxOf(c.clicksCount, existing.clicksCount)
                )
            } else {
                c
            }
        }
        merged.values.sortedWith(compareBy<AdCardDoc> { it.displayOrder }.thenBy { it.titleAr })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val cloudAdminMessages = isAuthorizedStream
        .flatMapLatest { ok -> if (ok) cloudRepo.observeAllAdminMessagesAdmin() else flowOf(emptyList()) }

    val allAdminMessages: StateFlow<List<AdminMessageDoc>> = combine(
        cloudAdminMessages,
        ecosystemRepo.adminMessages
    ) { cloud, local ->
        val merged = LinkedHashMap<String, AdminMessageDoc>()
        local.forEach { e ->
            merged[e.id] = AdminMessageDoc(
                id = e.id,
                targetType = e.targetType,
                targetGroup = e.targetGroup,
                targetUserUid = e.targetUserUid,
                targetUserEmail = e.targetUserEmail,
                titleAr = e.titleAr,
                titleEn = e.titleEn,
                bodyAr = e.bodyAr,
                bodyEn = e.bodyEn,
                messageType = e.messageType,
                priority = e.priority,
                imageUrl = e.imageUriOrUrl,
                scheduledAtMillis = e.scheduledAtMillis,
                active = e.delivered,
                readByUids = if (e.readByCurrentUser) listOf("local_user") else emptyList(),
                createdBy = e.sentByUid,
                createdByEmail = e.sentByEmail
            )
        }
        cloud.forEach { c -> merged[c.id] = c }
        merged.values.toList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adhkarVerificationReport: StateFlow<AdhkarVerificationReport> = allCmsContent
        .map { cmsItems ->
            val cmsAsDhikr = cmsItems
                .filter {
                    it.category == CmsContentCategory.MORNING_ADHKAR.key ||
                        it.category == CmsContentCategory.EVENING_ADHKAR.key
                }
                .map { c ->
                    DhikrItem(
                        id = c.id,
                        category = if (c.category == CmsContentCategory.EVENING_ADHKAR.key) AdhkarCategory.EVENING else AdhkarCategory.MORNING,
                        textAr = c.bodyAr,
                        targetCount = c.repetitionCount,
                        sourceAr = c.sourceAr,
                        sourceEn = c.sourceEn,
                        gradingAr = c.gradingAr,
                        gradingEn = c.gradingEn,
                        meaningAr = c.titleAr,
                        meaningEn = c.bodyEn
                    )
                }
            AdhkarVerificationEngine.verifyCollection(AdhkarCatalog.allAdhkar + cmsAsDhikr)
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            AdhkarVerificationEngine.verifyCollection(AdhkarCatalog.allAdhkar)
        )

    private data class EcosystemTelemetryBundle(
        val khatmPlansCount: Int = 0,
        val completedKhatmCount: Int = 0,
        val fastingDaysCount: Int = 0,
        val hifzSessionsCount: Int = 0,
        val weakVersesCount: Int = 0
    )

    private val ecosystemTelemetry = combine(
        ecosystemRepo.khatmPlans,
        ecosystemRepo.fastingLogs,
        ecosystemRepo.hifzRevisionLogs,
        ecosystemRepo.hifzWeakVerses
    ) { khatms, fasts, hifzLogs, weak ->
        EcosystemTelemetryBundle(
            khatmPlansCount = khatms.size,
            completedKhatmCount = khatms.count { it.isCompleted },
            fastingDaysCount = fasts.count { it.completed },
            hifzSessionsCount = hifzLogs.size,
            weakVersesCount = weak.count { !it.resolved }
        )
    }

    private val baseDashboardKpis = combine(
        allUsers,
        allCmsContent,
        allSupportTickets,
        allUserReports,
        dailyAnalytics
    ) { users, cms, tickets, reports, analytics ->
        val latest = analytics.lastOrNull()
        val activeUsers = users.count { it.status == "ACTIVE" }
        val suspended = users.count { it.status == "SUSPENDED" }
        val verified = users.count { it.verified }
        val totalQuran = analytics.sumOf { it.quranVersesRead } + users.sumOf { it.quranVersesRead }
        val totalAdhkar = analytics.sumOf { it.adhkarCompleted } + users.sumOf { it.adhkarCompleted }
        val totalAudio = analytics.sumOf { it.audioPlays } + users.sumOf { it.audioPlays }
        val totalTasbih = analytics.sumOf { it.tasbihTaps } + users.sumOf { it.tasbihCount }
        val mau = analytics.sumOf { it.activeUsers }.coerceAtLeast(activeUsers.toLong())
        val dau = (latest?.activeUsers ?: 0L).coerceAtLeast(if (activeUsers > 0) 1L else 0L)
        val sections = mapOf(
            "Home" to analytics.sumOf { it.sectionHomeHits },
            "Quran" to analytics.sumOf { it.sectionQuranHits },
            "Adhkar" to analytics.sumOf { it.sectionAdhkarHits },
            "Audio" to analytics.sumOf { it.sectionAudioHits }
        )
        val openTickets = tickets.count { it.status != "RESOLVED" }
        val pendingReports = reports.count { it.status == "PENDING" }
        val health = (100 - (pendingReports * 3) - (openTickets * 2)).coerceIn(60, 100)

        AdminDashboardKpis(
            totalUsers = users.size,
            activeUsers = activeUsers,
            suspendedUsers = suspended,
            verifiedUsers = verified,
            dailyActiveUsers = dau,
            monthlyActiveUsers = mau,
            newRegistrationsToday = latest?.newRegistrations ?: 0L,
            totalCmsItems = cms.size + AdhkarCatalog.allAdhkar.size,
            publishedCmsItems = cms.count { it.status == CmsWorkflowStatus.PUBLISHED.key } + AdhkarCatalog.allAdhkar.size,
            draftCmsItems = cms.count { it.status != CmsWorkflowStatus.PUBLISHED.key },
            openSupportTickets = openTickets,
            pendingUserReports = pendingReports,
            totalQuranVersesRead = totalQuran,
            totalAdhkarCompleted = totalAdhkar,
            totalAudioPlays = totalAudio,
            totalTasbihTaps = totalTasbih,
            sectionHits = sections,
            systemHealthScore = health
        )
    }

    val dashboardKpis: StateFlow<AdminDashboardKpis> = combine(
        baseDashboardKpis,
        ecosystemTelemetry,
        allAdCards,
        allAdminMessages,
        combine(systemErrorLogs, _serverTotalUsersCount) { errors, serverCount -> errors to serverCount }
    ) { base, eco, ads, msgs, (errors, serverCount) ->
        val healthAdjusted = (base.systemHealthScore - (errors.size.coerceAtMost(10))).coerceIn(50, 100)
        val exactTotalUsers = if (serverCount >= 0L) {
            maxOf(base.totalUsers, serverCount.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
        } else {
            base.totalUsers
        }
        base.copy(
            totalUsers = exactTotalUsers,
            systemHealthScore = healthAdjusted,
            khatmPlansCount = eco.khatmPlansCount,
            completedKhatmCount = eco.completedKhatmCount,
            fastingDaysCount = eco.fastingDaysCount,
            hifzSessionsCount = eco.hifzSessionsCount,
            weakVersesCount = eco.weakVersesCount,
            activeAdsCount = ads.count { it.isCurrentlyActive() },
            totalAdImpressions = ads.sumOf { it.impressionsCount },
            totalAdClicks = ads.sumOf { it.clicksCount },
            totalAdminMessagesSent = msgs.size,
            systemErrorCount = errors.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AdminDashboardKpis())

    init {
        refreshStorageMetrics()
    }

    fun syncAuthorizedRole(role: AdminRole) {
        _currentRole.value = role
        if (!role.isPrivileged) {
            _isPrivilegedUnlocked.value = false
        } else {
            refreshServerUserCount()
        }
    }

    fun refreshServerUserCount() = viewModelScope.launch {
        if (!_currentRole.value.isPrivileged) return@launch
        val count = cloudRepo.fetchTotalUsersCountAdmin()
        if (count >= 0L) {
            _serverTotalUsersCount.value = count
        }
    }

    fun searchUsersServer(query: String) = viewModelScope.launch {
        if (!_currentRole.value.isPrivileged) return@launch
        val clean = query.trim()
        if (clean.isBlank()) {
            _searchedUsers.value = emptyList()
            return@launch
        }
        _searchedUsers.value = cloudRepo.searchUsersAdmin(clean)
    }

    fun loadMoreUsersPage(pageSize: Int = 50) = viewModelScope.launch {
        if (!_currentRole.value.isPrivileged) return@launch
        val lastUid = (_pagedUsers.value.lastOrNull() ?: observedUsers.value.lastOrNull())?.uid
        val page = cloudRepo.fetchUsersPageAdmin(pageSize = pageSize, startAfterUid = lastUid)
        if (page.isNotEmpty()) {
            val merged = LinkedHashMap<String, UserAccountDoc>()
            _pagedUsers.value.forEach { merged[it.uid.ifBlank { it.id }] = it }
            page.forEach { merged[it.uid.ifBlank { it.id }] = it }
            _pagedUsers.value = merged.values.toList()
        }
    }

    fun loadMoreCmsContentPage(pageSize: Int = 40) = viewModelScope.launch {
        if (!_currentRole.value.isPrivileged) return@launch
        val cursor = (_pagedCmsContent.value.lastOrNull() ?: observedCmsContent.value.lastOrNull())?.updatedAt
        val page = cloudRepo.fetchCmsContentPageAdmin(pageSize = pageSize, startAfterUpdatedAt = cursor)
        if (page.isNotEmpty()) {
            _pagedCmsContent.value = (_pagedCmsContent.value + page).distinctBy { it.id }
        }
    }

    fun loadMoreSupportTicketsPage(pageSize: Int = 30) = viewModelScope.launch {
        if (!_currentRole.value.isPrivileged) return@launch
        val cursor = (_pagedSupportTickets.value.lastOrNull() ?: observedSupportTickets.value.lastOrNull())?.createdAt
        val page = cloudRepo.fetchSupportTicketsPageAdmin(pageSize = pageSize, startAfterCreatedAt = cursor)
        if (page.isNotEmpty()) {
            _pagedSupportTickets.value = (_pagedSupportTickets.value + page).distinctBy { it.id }
        }
    }

    fun loadMoreUserReportsPage(pageSize: Int = 30) = viewModelScope.launch {
        if (!_currentRole.value.isPrivileged) return@launch
        val cursor = (_pagedUserReports.value.lastOrNull() ?: observedUserReports.value.lastOrNull())?.createdAt
        val page = cloudRepo.fetchUserReportsPageAdmin(pageSize = pageSize, startAfterCreatedAt = cursor)
        if (page.isNotEmpty()) {
            _pagedUserReports.value = (_pagedUserReports.value + page).distinctBy { it.id }
        }
    }

    fun loadMoreAuditLogsPage(pageSize: Int = 40) = viewModelScope.launch {
        if (!_currentRole.value.isPrivileged) return@launch
        val cursor = (_pagedAuditLogs.value.lastOrNull() ?: observedAuditLogs.value.lastOrNull())?.createdAt
        val page = cloudRepo.fetchAuditLogsPageAdmin(pageSize = pageSize, startAfterCreatedAt = cursor)
        if (page.isNotEmpty()) {
            _pagedAuditLogs.value = (_pagedAuditLogs.value + page).distinctBy { it.id }
        }
    }

    fun loadMoreCompetitionEntriesPage(pageSize: Int = 30) = viewModelScope.launch {
        if (!_currentRole.value.isPrivileged) return@launch
        val cursor = (_pagedCompetitionEntries.value.lastOrNull() ?: observedCompetitionEntries.value.lastOrNull())?.submittedAt
        val page = cloudRepo.fetchCompetitionEntriesPageAdmin(pageSize = pageSize, startAfterSubmittedAt = cursor)
        if (page.isNotEmpty()) {
            _pagedCompetitionEntries.value = (_pagedCompetitionEntries.value + page).distinctBy { it.id }
        }
    }

    fun clearFeedback() {
        _adminFeedback.value = null
    }

    /**
     * Secondary security step (MFA / Owner Confirmation) layered on top of verified Google Sign-In
     * before destructive operations or Super Admin elevation. Protected by rate limiter.
     */
    fun verifySecondFactorEmailMatch(enteredEmail: String): Boolean {
        val now = System.currentTimeMillis()
        if (rateLimiter.isLocked(now)) {
            val sec = rateLimiter.remainingLockSeconds(now)
            _adminFeedback.value = "Security lock active. Retry in ${sec}s."
            return false
        }
        val currentEmail = FirebaseAuth.getInstance().currentUser?.email ?: ""
        return if (enteredEmail.trim().equals(currentEmail, ignoreCase = true) && currentEmail.isNotBlank()) {
            rateLimiter.recordSuccess()
            _isPrivilegedUnlocked.value = true
            viewModelScope.launch {
                cloudRepo.recordAuditLog("MFA_VERIFIED", "SECURITY", "INFO", "Secondary email identity verification passed")
            }
            _adminFeedback.value = "Privileged session verified"
            true
        } else {
            val locked = rateLimiter.recordFailure(now)
            viewModelScope.launch {
                cloudRepo.recordAuditLog(
                    "MFA_FAILED",
                    "SECURITY",
                    if (locked) "CRITICAL" else "WARNING",
                    "Failed admin confirmation attempt (locked=$locked)"
                )
            }
            _adminFeedback.value = if (locked) {
                "Too many failed attempts. Locked for 2 minutes."
            } else {
                "Verification failed (${rateLimiter.failedAttemptCount(now)}/5)"
            }
            false
        }
    }

    /**
     * Immediately locks the privileged MFA session (Panic Freeze) so all sensitive operations
     * require fresh second-factor verification.
     */
    fun lockPrivilegedSession() {
        _isPrivilegedUnlocked.value = false
        _adminFeedback.value = "تم تجميد الجلسة الحساسة وإقفال MFA فوراً"
        viewModelScope.launch {
            cloudRepo.recordAuditLog(
                "PANIC_FREEZE_MFA",
                "SECURITY",
                "WARNING",
                "Owner manually triggered immediate MFA session lock."
            )
        }
    }

    fun executeEmergencyOwnerRecovery() = viewModelScope.launch {
        val user = FirebaseAuth.getInstance().currentUser
        if (!FirebaseAuthHelper.isBootstrappedOwner(user)) {
            _adminFeedback.value = "Emergency recovery is strictly restricted to the verified primary Owner account."
            return@launch
        }
        val res = cloudRepo.syncCurrentUserProfile(preferredLanguage = "ar", cityName = "Makkah")
        if (res.isSuccess) {
            cloudRepo.recordAuditLog("OWNER_EMERGENCY_RECOVERY", "SECURITY", "CRITICAL", "Re-verified primary owner Super Admin access")
            _currentRole.value = AdminRole.SUPER_ADMIN
            _isPrivilegedUnlocked.value = true
            _adminFeedback.value = "Owner Super Admin access verified and restored."
        } else {
            _adminFeedback.value = "Recovery error: ${res.exceptionOrNull()?.message}"
        }
    }

    // --- User Management Actions ---

    fun updateUser(
        user: UserAccountDoc,
        newDisplayName: String,
        newStatus: String,
        newVerified: Boolean,
        newRole: AdminRole,
        newVerifiedBadgeLabel: String = user.verifiedBadgeLabel
    ) = viewModelScope.launch {
        if (!_currentRole.value.canManageUsers) {
            _adminFeedback.value = "Insufficient role permission to edit users."
            return@launch
        }
        if (newRole.key != user.role && !_currentRole.value.canAssignRoles) {
            _adminFeedback.value = "Only the verified Super Admin / Owner may assign or revoke roles."
            return@launch
        }
        val result = cloudRepo.updateUserByAdmin(
            targetUid = user.uid,
            displayName = newDisplayName,
            status = newStatus,
            verified = newVerified,
            role = newRole.key,
            targetEmail = user.email,
            verifiedBadgeLabel = newVerifiedBadgeLabel
        )
        _adminFeedback.value = if (result.isSuccess) {
            "User ${user.email} updated"
        } else {
            result.exceptionOrNull()?.message ?: "Update failed"
        }
    }

    fun quickToggleUserVerification(user: UserAccountDoc, verified: Boolean) = viewModelScope.launch {
        if (!_currentRole.value.canManageUsers) {
            _adminFeedback.value = "صلاحية غير كافية لتوثيق الحسابات."
            return@launch
        }
        val badge = if (verified) user.verifiedBadgeLabel.ifBlank { "موثّق" } else ""
        val result = cloudRepo.quickToggleUserVerification(user.uid, verified, badge)
        _adminFeedback.value = if (result.isSuccess) {
            if (verified) "تم توثيق حساب ${user.displayName.ifBlank { user.email }} بنجاح ✓"
            else "تم إلغاء توثيق حساب ${user.displayName.ifBlank { user.email }}"
        } else {
            result.exceptionOrNull()?.message ?: "تعذّر تحديث التوثيق"
        }
    }

    fun deleteUser(user: UserAccountDoc) = viewModelScope.launch {
        if (_currentRole.value != AdminRole.SUPER_ADMIN) {
            _adminFeedback.value = "Only the Super Admin / Owner may delete accounts."
            return@launch
        }
        val result = cloudRepo.deleteUserAccountAdmin(user.uid, user.email)
        _adminFeedback.value = if (result.isSuccess) {
            "User account removed with audit log"
        } else {
            result.exceptionOrNull()?.message ?: "Delete failed"
        }
    }

    fun resolveUserReport(reportId: String, status: String, note: String) = viewModelScope.launch {
        val result = cloudRepo.resolveUserReport(reportId, status, note)
        _adminFeedback.value = if (result.isSuccess) "Report marked $status" else "Failed to update report"
    }

    // --- CMS Content Management & Revisions ---

    fun selectContentForRevisions(contentId: String?) {
        _selectedRevisionContentId.value = contentId
    }

    fun saveCmsItem(item: CmsContentDoc, changeSummary: String) = viewModelScope.launch {
        if (!_currentRole.value.canManageContent) {
            _adminFeedback.value = "Insufficient permission to edit CMS content."
            return@launch
        }
        if (item.titleAr.isBlank() || item.bodyAr.isBlank() || item.sourceAr.isBlank()) {
            _adminFeedback.value = "Arabic title, Arabic text, and scholarly source are required."
            return@launch
        }
        val result = cloudRepo.upsertCmsContent(item, changeSummary.ifBlank { "Updated via Admin CMS" })
        _adminFeedback.value = if (result.isSuccess) {
            "CMS content saved (${item.status})"
        } else {
            result.exceptionOrNull()?.message ?: "CMS save failed"
        }
    }

    fun restoreCmsRevision(item: CmsContentDoc, rev: CmsRevisionDoc) = viewModelScope.launch {
        val restored = item.copy(
            bodyAr = rev.bodyAr,
            bodyEn = rev.bodyEn,
            sourceAr = rev.sourceAr.ifBlank { item.sourceAr },
            repetitionCount = rev.repetitionCount.coerceAtLeast(1),
            status = rev.status
        )
        saveCmsItem(restored, "Restored from version v${rev.version}")
    }

    fun deleteCmsItem(contentId: String) = viewModelScope.launch {
        val result = cloudRepo.deleteCmsContent(contentId)
        _adminFeedback.value = if (result.isSuccess) "CMS entry deleted" else "Delete failed"
    }

    // --- Global App Settings, Founder Profile, Contact & Maintenance ---

    fun saveGlobalConfig(config: GlobalAppConfigDoc) = viewModelScope.launch {
        if (_currentRole.value != AdminRole.SUPER_ADMIN) {
            _adminFeedback.value = "Only Super Admin / Owner can modify global settings."
            return@launch
        }
        val result = cloudRepo.saveGlobalAppConfig(config)
        _adminFeedback.value = if (result.isSuccess) {
            "Live global settings published across NOOR"
        } else {
            result.exceptionOrNull()?.message ?: "Settings save failed"
        }
    }

    // --- Announcements & Support Tickets ---

    fun publishAnnouncement(
        id: String? = null,
        titleAr: String,
        titleEn: String,
        bodyAr: String,
        bodyEn: String,
        kind: String,
        active: Boolean = true,
        scheduledAtMillis: Long = 0L
    ) = viewModelScope.launch {
        val res = cloudRepo.publishAnnouncement(id, titleAr, titleEn, bodyAr, bodyEn, kind, active, scheduledAtMillis)
        _adminFeedback.value = if (res.isSuccess) "Announcement published" else "Announcement publish failed"
    }

    fun deleteAnnouncement(id: String) = viewModelScope.launch {
        val res = cloudRepo.deleteAnnouncement(id)
        _adminFeedback.value = if (res.isSuccess) "Announcement removed" else "Delete failed"
    }

    fun replySupportTicket(ticketId: String, status: String, reply: String) = viewModelScope.launch {
        val res = cloudRepo.replyToSupportTicket(ticketId, status, reply)
        _adminFeedback.value = if (res.isSuccess) "Support ticket updated ($status)" else "Ticket update failed"
    }

    // --- System Management: Backups, Snapshots, Content Export/Import, Cache ---

    fun refreshStorageMetrics() = viewModelScope.launch {
        _storageMetrics.value = localRepo.computeStorageMetrics()
    }

    fun createRollbackSnapshot(label: String) = viewModelScope.launch {
        localRepo.createRollbackSnapshot(label)
        cloudRepo.recordAuditLog("CREATE_SNAPSHOT", "SYSTEM", "INFO", "Created local rollback snapshot: $label")
        refreshStorageMetrics()
        _adminFeedback.value = "Rollback snapshot created"
    }

    fun restoreRollbackSnapshot(snapshot: BackupSnapshotEntity) = viewModelScope.launch {
        val ok = localRepo.importBackupJson(snapshot.payloadJson)
        cloudRepo.recordAuditLog("RESTORE_SNAPSHOT", "SYSTEM", "CRITICAL", "Restored snapshot #${snapshot.id} (${snapshot.label}): ok=$ok")
        _adminFeedback.value = if (ok) "Snapshot '${snapshot.label}' restored" else "Snapshot restore failed"
    }

    fun deleteRollbackSnapshot(id: Long) = viewModelScope.launch {
        localRepo.deleteRollbackSnapshot(id)
        refreshStorageMetrics()
    }

    fun clearTemporaryCaches() = viewModelScope.launch {
        localRepo.clearTemporaryCaches()
        cloudRepo.recordAuditLog("CLEAR_CACHE", "SYSTEM", "INFO", "Cleared temporary audio and app caches")
        refreshStorageMetrics()
        _adminFeedback.value = "Temporary caches cleared"
    }

    fun clearSystemErrorLogs() = viewModelScope.launch {
        localRepo.clearSystemErrorLogs()
        _adminFeedback.value = "System error logs cleared"
    }

    fun exportAllCmsJson(): String = localRepo.exportCmsItemsToJson(allCmsContent.value)

    fun importCmsJson(json: String) = viewModelScope.launch {
        val parsed = localRepo.parseCmsItemsFromJson(json)
        if (parsed.isEmpty()) {
            _adminFeedback.value = "No valid NOOR CMS items found in JSON"
            return@launch
        }
        var imported = 0
        parsed.forEach { item ->
            val res = cloudRepo.upsertCmsContent(item.copy(status = CmsWorkflowStatus.DRAFT.key), "Imported via JSON")
            if (res.isSuccess) imported++
        }
        _adminFeedback.value = "Imported $imported CMS entries as DRAFT for verification"
    }

    // --- Super Admin Exclusive: Administrative Advertisement Cards ---

    fun saveAdCard(card: AdCardDoc) = viewModelScope.launch {
        if (!_currentRole.value.canManageAds) {
            _adminFeedback.value = "فقط المالك / المشرف الأعلى يمكنه إدارة بطاقات الإعلانات."
            return@launch
        }
        if (card.titleAr.isBlank() && card.titleEn.isBlank()) {
            _adminFeedback.value = "عنوان بطاقة الإعلان مطلوب."
            return@launch
        }
        if (!AdPlacement.isAllowedPlacement(card.placement)) {
            _adminFeedback.value = "موضع العرض غير مسموح (يُمنع عرض الإعلانات في القرآن أو الحفظ أو الصلاة)."
            return@launch
        }
        if (!NoorSecurityValidators.isSafeOptionalHttpsUrl(card.destinationUrl)) {
            _adminFeedback.value = "رابط الوجهة يجب أن يبدأ بـ https:// وبصيغة صحيحة."
            return@launch
        }
        val adId = card.id.ifBlank { "ad_${UUID.randomUUID().toString().take(10)}" }
        val normalized = card.copy(
            id = adId,
            titleAr = card.titleAr.ifBlank { card.titleEn }.trim().take(180),
            titleEn = card.titleEn.ifBlank { card.titleAr }.trim().take(180),
            placement = AdPlacement.fromKey(card.placement).key,
            displayOrder = card.displayOrder.coerceIn(1, 999)
        )
        // Always persist locally in Room so it works offline & supports local Photo Picker URIs
        ecosystemRepo.saveAdCardLocal(
            AdminAdCardEntity(
                id = normalized.id,
                titleAr = normalized.titleAr,
                titleEn = normalized.titleEn,
                descriptionAr = normalized.descriptionAr,
                descriptionEn = normalized.descriptionEn,
                imageUriOrUrl = normalized.imageUrl,
                destinationUrl = normalized.destinationUrl,
                placement = normalized.placement,
                enabled = normalized.enabled,
                startAtMillis = normalized.startAtMillis,
                endAtMillis = normalized.endAtMillis,
                displayOrder = normalized.displayOrder,
                impressionsCount = normalized.impressionsCount,
                clicksCount = normalized.clicksCount,
                createdBy = FirebaseAuth.getInstance().currentUser?.uid ?: "super_admin"
            )
        )
        val cloudRes = cloudRepo.upsertAdCard(normalized)
        _adminFeedback.value = if (cloudRes.isSuccess) {
            "تم حفظ ونشر بطاقة الإعلان بنجاح"
        } else {
            "تم حفظ البطاقة محلياً (السحابة: ${cloudRes.exceptionOrNull()?.message ?: "غير متصل"})"
        }
    }

    fun toggleAdCardEnabled(card: AdCardDoc, enabled: Boolean) {
        saveAdCard(card.copy(enabled = enabled))
    }

    fun deleteAdCard(adId: String) = viewModelScope.launch {
        if (!_currentRole.value.canManageAds) {
            _adminFeedback.value = "فقط المالك / المشرف الأعلى يمكنه حذف بطاقات الإعلانات."
            return@launch
        }
        ecosystemRepo.deleteAdCardLocal(adId)
        val cloudRes = cloudRepo.deleteAdCard(adId)
        _adminFeedback.value = if (cloudRes.isSuccess) {
            "تم حذف بطاقة الإعلان مع تسجيل العملية في سجل التدقيق"
        } else {
            "تم حذف البطاقة محلياً"
        }
    }

    // --- Admin-to-User Messaging & Notifications ---

    fun sendAdminMessage(message: AdminMessageDoc) = viewModelScope.launch {
        if (!_currentRole.value.canSendAdminMessages) {
            _adminFeedback.value = "لا تملك صلاحية إرسال رسائل أو إشعارات للمستخدمين."
            return@launch
        }
        if (message.titleAr.isBlank() && message.titleEn.isBlank()) {
            _adminFeedback.value = "عنوان الرسالة مطلوب."
            return@launch
        }
        if (message.bodyAr.isBlank() && message.bodyEn.isBlank()) {
            _adminFeedback.value = "نص الرسالة مطلوب."
            return@launch
        }
        if (message.targetType == "USER" && message.targetUserUid.isBlank() && message.targetUserEmail.isBlank()) {
            _adminFeedback.value = "يرجى اختيار المستخدم المستهدف."
            return@launch
        }
        val msgId = message.id.ifBlank { "msg_${UUID.randomUUID().toString().take(10)}" }
        val user = FirebaseAuth.getInstance().currentUser
        val normalized = message.copy(
            id = msgId,
            titleAr = message.titleAr.ifBlank { message.titleEn }.trim().take(200),
            titleEn = message.titleEn.ifBlank { message.titleAr }.trim().take(200),
            bodyAr = message.bodyAr.ifBlank { message.bodyEn }.trim().take(2500),
            bodyEn = message.bodyEn.ifBlank { message.bodyAr }.trim().take(2500),
            active = true,
            createdBy = user?.uid ?: "admin",
            createdByEmail = user?.email ?: ""
        )
        ecosystemRepo.saveAdminMessageLocal(
            AdminMessageEntity(
                id = normalized.id,
                targetType = normalized.targetType,
                targetGroup = normalized.targetGroup,
                targetUserUid = normalized.targetUserUid,
                targetUserEmail = normalized.targetUserEmail,
                titleAr = normalized.titleAr,
                titleEn = normalized.titleEn,
                bodyAr = normalized.bodyAr,
                bodyEn = normalized.bodyEn,
                messageType = normalized.messageType,
                priority = normalized.priority,
                imageUriOrUrl = normalized.imageUrl,
                scheduledAtMillis = normalized.scheduledAtMillis,
                sentByUid = normalized.createdBy,
                sentByEmail = normalized.createdByEmail,
                delivered = true,
                readByCurrentUser = false
            )
        )
        val cloudRes = cloudRepo.sendAdminMessage(normalized)
        _adminFeedback.value = if (cloudRes.isSuccess) {
            "تم إرسال الرسالة وحفظها في سجل التنبيهات بنجاح"
        } else {
            "تم حفظ الرسالة محلياً في صندوق الإشعارات"
        }
    }

    fun deleteAdminMessage(messageId: String) = viewModelScope.launch {
        if (!_currentRole.value.canSendAdminMessages) {
            _adminFeedback.value = "صلاحية غير كافية."
            return@launch
        }
        ecosystemRepo.deleteAdminMessageLocal(messageId)
        cloudRepo.deleteAdminMessage(messageId)
        _adminFeedback.value = "تم حذف الرسالة الإدارية"
    }

    // -------------------------------------------------------------------------
    // Super Admin Published Videos Management (Edit & Delete)
    // -------------------------------------------------------------------------

    fun updatePublishedVideo(updated: IslamicVideoItem) = viewModelScope.launch {
        if (!_currentRole.value.canManageContent) {
            _adminFeedback.value = "صلاحية غير كافية لتعديل الفيديو."
            return@launch
        }
        val cleanTitle = updated.titleAr.trim().ifBlank { updated.titleEn.trim() }
        if (cleanTitle.isBlank()) {
            _adminFeedback.value = "عنوان الفيديو مطلوب."
            return@launch
        }
        videoRepo.updateVideo(
            updated.copy(
                titleAr = cleanTitle,
                titleEn = updated.titleEn.trim().ifBlank { cleanTitle }
            )
        )
        runCatching {
            cloudRepo.recordAuditLog("UPDATE_VIDEO", "CMS_VIDEOS", "INFO", "Updated video: ${cleanTitle.take(60)}")
        }
        _adminFeedback.value = "تم تحديث الفيديو بنجاح"
    }

    fun deletePublishedVideo(videoId: String) = viewModelScope.launch {
        if (!_currentRole.value.canManageContent) {
            _adminFeedback.value = "صلاحية غير كافية لحذف الفيديو."
            return@launch
        }
        videoRepo.removeUserVideo(videoId)
        runCatching {
            cloudRepo.recordAuditLog("DELETE_VIDEO", "CMS_VIDEOS", "WARNING", "Deleted published video: $videoId")
        }
        _adminFeedback.value = "تم حذف الفيديو بنجاح"
    }

    // -------------------------------------------------------------------------
    // Super Admin Custom Reciters Studio (Phone Audio Upload -> Reciters List)
    // -------------------------------------------------------------------------

    fun addCustomReciterFromPhone(
        nameAr: String,
        nameEn: String,
        styleAr: String,
        styleEn: String,
        surahTitleAr: String,
        surahTitleEn: String,
        surahNumber: Int,
        pickedAudioUri: Uri?,
        remoteAudioUrl: String
    ) = viewModelScope.launch {
        if (!_currentRole.value.canManageContent) {
            _adminFeedback.value = "صلاحية غير كافية لإضافة القراء."
            return@launch
        }
        val email = FirebaseAuth.getInstance().currentUser?.email.orEmpty()
        val localResult = customReciterRepo.addCustomReciterFromPhone(
            nameAr = nameAr,
            nameEn = nameEn,
            styleAr = styleAr,
            styleEn = styleEn,
            surahTitleAr = surahTitleAr,
            surahTitleEn = surahTitleEn,
            surahNumber = surahNumber,
            pickedAudioUri = pickedAudioUri,
            remoteAudioUrl = remoteAudioUrl,
            addedByEmail = email
        )
        if (localResult.isFailure) {
            _adminFeedback.value = localResult.exceptionOrNull()?.message ?: "تعذّر حفظ القارئ"
            return@launch
        }
        val created = localResult.getOrThrow()
        runCatching {
            cloudRepo.upsertCustomReciterCloud(
                CustomReciterDoc(
                    id = created.id,
                    nameAr = created.nameAr,
                    nameEn = created.nameEn,
                    styleAr = created.styleAr,
                    styleEn = created.styleEn,
                    surahTitleAr = created.surahTitleAr,
                    surahTitleEn = created.surahTitleEn,
                    surahNumber = created.surahNumber,
                    audioUrl = created.audioUrl,
                    fileName = created.fileName,
                    addedByEmail = email,
                    active = true
                )
            )
        }
        _adminFeedback.value = "تمت إضافة القارئ (${created.nameAr}) وملفه الصوتي إلى قائمة القراء بنجاح ✓"
    }

    fun deleteCustomReciter(reciterId: String) = viewModelScope.launch {
        if (!_currentRole.value.canManageContent) {
            _adminFeedback.value = "صلاحية غير كافية لحذف القارئ."
            return@launch
        }
        customReciterRepo.deleteCustomReciter(reciterId)
        runCatching { cloudRepo.deleteCustomReciterCloud(reciterId) }
        _adminFeedback.value = "تم حذف القارئ من القائمة"
    }

    fun previewCustomReciter(item: CustomReciterItem) {
        val track = item.toAudioTrackItem()
        if (audioState.value.currentTrack?.id == track.id) {
            quranAudioPlayer.togglePauseResume()
        } else {
            quranAudioPlayer.playTrackQueue(listOf(track), 0)
        }
    }

    fun stopPreviewAudio() {
        quranAudioPlayer.stop()
    }

    // -------------------------------------------------------------------------
    // Super Admin Grand Competitions & Contestant Applicants Management
    // -------------------------------------------------------------------------

    fun saveOfficialCompetition(doc: CompetitionDoc) = viewModelScope.launch {
        if (!_currentRole.value.canManageContent) {
            _adminFeedback.value = "صلاحية غير كافية لإدارة المسابقات الرسمية."
            return@launch
        }
        val res = cloudRepo.saveCompetitionAdmin(doc)
        _adminFeedback.value = if (res.isSuccess) {
            "تم حفظ ونشر المسابقة الرسمية (${doc.titleAr}) بنجاح 🏆"
        } else {
            res.exceptionOrNull()?.message ?: "تعذّر حفظ المسابقة"
        }
    }

    fun toggleOfficialCompetitionActive(doc: CompetitionDoc, active: Boolean) {
        saveOfficialCompetition(doc.copy(active = active))
    }

    fun deleteOfficialCompetition(competitionId: String) = viewModelScope.launch {
        if (_currentRole.value != AdminRole.SUPER_ADMIN) {
            _adminFeedback.value = "حذف المسابقات الرسمية حصري للمالك / السوبر أدمن."
            return@launch
        }
        val res = cloudRepo.deleteCompetitionAdmin(competitionId)
        _adminFeedback.value = if (res.isSuccess) {
            "تم حذف المسابقة الرسمية بنجاح"
        } else {
            res.exceptionOrNull()?.message ?: "تعذّر حذف المسابقة"
        }
    }

    fun reviewCompetitionEntry(
        entryId: String,
        awardStatus: String,
        adminNote: String,
        awardRank: Int = 0,
        awardRewardText: String = ""
    ) = viewModelScope.launch {
        if (!_currentRole.value.canManageUsers) {
            _adminFeedback.value = "صلاحية غير كافية لاعتماد نتائج المتسابقين."
            return@launch
        }
        val res = cloudRepo.reviewCompetitionEntryAdmin(
            entryId = entryId,
            awardStatus = awardStatus,
            adminNote = adminNote,
            awardRank = awardRank,
            awardRewardText = awardRewardText
        )
        _adminFeedback.value = if (res.isSuccess) {
            when (awardStatus) {
                "WINNER" -> if (awardRank > 0) "تم تتويج المتسابق بالمركز #$awardRank بنجاح 👑" else "تم تتويج المتسابق كفائز رسمي 👑"
                "APPROVED" -> "تم اعتماد نتيجة المتسابق بنجاح ✓"
                "DISQUALIFIED" -> "تم استبعاد المشاركة"
                else -> "تم تحديث حالة المتسابق"
            }
        } else {
            res.exceptionOrNull()?.message ?: "تعذّر تحديث حالة المتسابق"
        }
    }

    /**
     * Exclusively invoked by Super Admin / Admin to formally crown a contestant as WINNER,
     * attach the verified official certificate serial code, and dispatch an immediate in-app
     * direct notification message to the winner so their certificate unlocks in their vault.
     */
    fun issueOfficialCertificateToWinner(
        entry: CompetitionEntryDoc,
        awardRank: Int,
        awardRewardText: String,
        commendationNote: String,
        serialCode: String
    ) = viewModelScope.launch {
        if (!_currentRole.value.canManageUsers) {
            _adminFeedback.value = "صلاحية غير كافية: إصدار الشهادات حصري للسوبر أدمن."
            return@launch
        }
        val cleanRank = awardRank.coerceIn(1, 20)
        val cleanReward = awardRewardText.trim().take(300)
        val rankLabelAr = com.example.domain.competition.GrandCompetitionEngine.formatRankLabelAr(cleanRank)
        val finalNote = buildString {
            append(commendationNote.trim().ifBlank { "مبارك الفوز والتميز — تم اعتماد وإصدار شهادتك الرسمية من إدارة نور 🏆" })
            if (!contains(serialCode)) {
                append(" · الرقم المرجعي: $serialCode")
            }
        }.take(500)

        val reviewRes = cloudRepo.reviewCompetitionEntryAdmin(
            entryId = entry.id,
            awardStatus = "WINNER",
            adminNote = finalNote,
            awardRank = cleanRank,
            awardRewardText = cleanReward
        )
        if (reviewRes.isFailure) {
            _adminFeedback.value = reviewRes.exceptionOrNull()?.message ?: "تعذّر اعتماد الفائز وإصدار الشهادة"
            return@launch
        }

        if (entry.userId.isNotBlank()) {
            val winnerName = entry.contestantName.ifBlank { "فائز نور" }
            val rewardLineAr = if (cleanReward.isNotBlank()) "\n🎁 المكافأة المعتمدة: $cleanReward" else ""
            val directMsg = AdminMessageDoc(
                targetType = "USER",
                targetGroup = "ALL",
                targetUserUid = entry.userId,
                targetUserEmail = entry.contestantEmail,
                titleAr = "🏆 مبارك! تم إصدار شهادتك الرسمية من إدارة نور",
                titleEn = "🏆 Congratulations! Your Official NOOR Certificate Is Ready",
                bodyAr = "مبارك للفائز/ة $winnerName حصولك على $rankLabelAr في «${entry.competitionTitleAr}» بنتيجة ${entry.scorePercent}٪!$rewardLineAr\n" +
                    "الرقم المرجعي للشهادة: $serialCode\n" +
                    "يمكنك الآن فتح قسم «شهاداتي المعتمدة 🏆» في التطبيق لحفظ شهادتك الرسمية ومشاركتها.",
                bodyEn = "Congratulations $winnerName! You have been officially crowned #$cleanRank in '${entry.competitionTitleAr}' (${entry.scorePercent}%). Certificate Serial: $serialCode. Open 'My Official Certificates' to download & share it.",
                messageType = com.example.data.cloud.AdminMessageType.DIRECT.key,
                priority = com.example.data.cloud.AdminMessagePriority.HIGH.key,
                active = true
            )
            cloudRepo.sendAdminMessage(directMsg)
        }

        _adminFeedback.value = "تم اعتماد الفائز ($rankLabelAr) وإرسال إشعار الشهادة الرسمية بنجاح 🏆"
    }

    fun deleteCompetitionEntry(entryId: String) = viewModelScope.launch {
        if (_currentRole.value != AdminRole.SUPER_ADMIN) {
            _adminFeedback.value = "حذف سجلات المتسابقين حصري للمالك / السوبر أدمن."
            return@launch
        }
        val res = cloudRepo.deleteCompetitionEntryAdmin(entryId)
        _adminFeedback.value = if (res.isSuccess) {
            "تم حذف سجل المتسابق من المسابقة"
        } else {
            res.exceptionOrNull()?.message ?: "تعذّر حذف السجل"
        }
    }

    suspend fun verifyLocalAuditChainIntegrity(): Pair<Int, Boolean> =
        ecosystemRepo.verifyLocalAuditChainIntegrity()

    suspend fun runFullDatabaseEncryptionAudit(): com.example.data.repository.RoomSecurityAuditReport =
        ecosystemRepo.runFullDatabaseEncryptionAudit()

    // ======================== SUPER ADMIN NOOR AI KNOWLEDGE FILES ========================

    fun importAiKnowledgeFileForAdmin(fileName: String, bytes: ByteArray, category: String = "AUTO") = viewModelScope.launch {
        if (!_currentRole.value.canManageContent) {
            _adminFeedback.value = "صلاحية تغذية ذكاء نور بملفات المعرفة مخصصة للسوبر أدمن."
            return@launch
        }
        runCatching {
            val batch = ecosystemRepo.importAiDocumentBytes(
                fileName = fileName,
                bytes = bytes,
                category = category,
                autoApprove = true,
                actorName = _currentRole.value.key
            )
            val stats = ecosystemRepo.reindexLocalKnowledge()
            val warn = batch.warningAr?.let { " — $it" }.orEmpty()
            _adminFeedback.value = "تمت تغذية ذكاء نور بـ ${batch.items.size} مادة من «$fileName» (الإجمالي المفهرس: ${stats.approvedEntries})$warn"
        }.onFailure {
            _adminFeedback.value = "تعذّر قراءة الملف «$fileName»: تأكد أنه ملف JSON أو TXT أو PDF نصي صالح."
        }
    }

    fun loadBundledMasterAiPackForAdmin() = viewModelScope.launch {
        if (!_currentRole.value.canManageContent) {
            _adminFeedback.value = "صلاحية إدارة ذكاء نور مخصصة للسوبر أدمن."
            return@launch
        }
        runCatching {
            val batch = ecosystemRepo.installBundledMasterKnowledge()
            val stats = ecosystemRepo.reindexLocalKnowledge()
            _adminFeedback.value = if (batch.items.isNotEmpty()) {
                "تم تحميل الحزمة الشاملة (+${batch.items.size} مادة موثقة · الإجمالي: ${stats.approvedEntries})"
            } else {
                "الحزمة العلمية الشاملة مفعّلة ومفهرسة بالكامل (${stats.approvedEntries} مادة)"
            }
        }.onFailure {
            _adminFeedback.value = "تعذّر تحميل الحزمة الشاملة: ${it.localizedMessage ?: "خطأ غير متوقع"}"
        }
    }

    fun shareAiKnowledgePackForAdmin(context: android.content.Context) = viewModelScope.launch {
        runCatching {
            val file = ecosystemRepo.prepareKnowledgeJsonShareFile(context.cacheDir)
            val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(android.content.Intent.EXTRA_STREAM, uri)
                putExtra(android.content.Intent.EXTRA_SUBJECT, "ملف معرفة ذكاء نور (NOOR Local AI)")
                clipData = android.content.ClipData.newRawUri("noor_ai_master_knowledge.json", uri)
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = android.content.Intent.createChooser(sendIntent, "حفظ أو مشاركة ملف ذكاء نور (.json)").apply {
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            _adminFeedback.value = "تم تجهيز ملف المعرفة (noor_ai_master_knowledge.json) للمشاركة أو الحفظ"
        }.onFailure {
            _adminFeedback.value = "تعذّر تصدير ملف المعرفة على هذا الجهاز"
        }
    }
}


