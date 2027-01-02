package com.example.data.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * Verified initial application owner email (bootstrapped Super Admin).
 */
object NoorPlatformConstants {
    const val PRIMARY_OWNER_EMAIL = "mustafa20090520@gmail.com"
    const val APP_VERSION_NAME = "4.2.49"
    const val APP_VERSION_TAG = "v4.2.49"

    // Part 4 — Official Founder Profile (exact verified biography, no invented achievements)
    const val FOUNDER_NAME = "Osama"
    const val FOUNDER_TITLE_EN = "Founder & Creator of NOOR"
    const val FOUNDER_TITLE_AR = "مؤسس ومُبتكر تطبيق نور"
    const val FOUNDER_PROJECT_EN = "NOOR — The Complete Islamic Companion"
    const val FOUNDER_PROJECT_AR = "نور — الرفيق الإسلامي المتكامل"
    const val FOUNDER_BIO_EN =
        "Osama is the founder and creator of NOOR, an Islamic digital platform built with a vision of making authentic Islamic knowledge, daily worship, and spiritual resources more accessible through modern technology.\n\n" +
            "His vision is to combine the timeless values of Islam with thoughtful digital innovation, creating a beautiful and reliable experience for Muslims around the world.\n\n" +
            "NOOR represents a commitment to authenticity, simplicity, privacy, and continuous improvement."
    const val FOUNDER_BIO_AR =
        "أسامة هو مؤسس ومُبتكر منصة نور (NOOR)، وهي منصة إسلامية رقمية بُنيت برؤية تهدف إلى جعل المعرفة الإسلامية الأصيلة والعبادة اليومية والموارد الروحية أكثر سهولة ويسراً عبر التقنية الحديثة.\n\n" +
            "تتمثل رؤيته في الجمع بين القيم الإسلامية الخالدة والابتكار الرقمي المدروس، لتقديم تجربة جميلة وموثوقة للمسلمين حول العالم.\n\n" +
            "يمثل نور التزاماً بالأصالة والبساطة والخصوصية والتطوير المستمر."

    // Part 5 — Official Contact & Support Channels (NO invented Telegram username)
    const val SUPPORT_EMAIL = "habiybullohy@gmail.com"
    const val SUPPORT_WHATSAPP = "+963 984 215 420"
    const val SUPPORT_TELEGRAM = "+963 984 215 420"
    const val SUPPORT_WHATSAPP_URL = "https://wa.me/963984215420"
    const val SUPPORT_TELEGRAM_URL = "https://t.me/+963984215420"
    const val DEFAULT_UPDATE_CHANNEL_URL = "https://t.me/Noor_ui"
}

enum class AdminRole(val key: String, val labelAr: String, val labelEn: String) {
    USER("USER", "مستخدم", "User"),
    SUPPORT_AGENT("SUPPORT_AGENT", "فريق الدعم", "Support Agent"),
    CONTENT_MODERATOR("CONTENT_MODERATOR", "مراجع المحتوى", "Content Moderator"),
    ADMIN("ADMIN", "مشرف", "Administrator"),
    SUPER_ADMIN("SUPER_ADMIN", "المالك / المشرف الأعلى", "Super Admin (Owner)");

    val isPrivileged: Boolean get() = this != USER
    val canManageContent: Boolean get() = this == SUPER_ADMIN || this == ADMIN || this == CONTENT_MODERATOR
    val canManageSupport: Boolean get() = this == SUPER_ADMIN || this == ADMIN || this == SUPPORT_AGENT
    val canManageUsers: Boolean get() = this == SUPER_ADMIN || this == ADMIN
    val canAssignRoles: Boolean get() = this == SUPER_ADMIN
    val canManageAds: Boolean get() = this == SUPER_ADMIN
    val canControlGlobalFeatures: Boolean get() = this == SUPER_ADMIN
    val canSendAdminMessages: Boolean get() = this == SUPER_ADMIN || this == ADMIN

    companion object {
        fun fromKey(key: String?): AdminRole =
            entries.firstOrNull { it.key == key } ?: USER
    }
}

enum class CmsWorkflowStatus(val key: String, val labelAr: String, val labelEn: String) {
    DRAFT("DRAFT", "مسودة", "Draft"),
    REVIEW("REVIEW", "قيد المراجعة", "In Review"),
    VERIFIED("VERIFIED", "موثّق", "Verified"),
    PUBLISHED("PUBLISHED", "منشور", "Published");

    companion object {
        fun fromKey(key: String?): CmsWorkflowStatus =
            entries.firstOrNull { it.key == key } ?: DRAFT
    }
}

/**
 * All 16 CMS Content Categories manageable in the Super Admin Control Center.
 */
enum class CmsContentCategory(val key: String, val labelAr: String, val labelEn: String) {
    QURAN_RESOURCES("quran_resources", "موارد القرآن الكريم", "Quran Resources"),
    TAFSIR("tafsir", "التفسير", "Tafsir"),
    MORNING_ADHKAR("morning_adhkar", "أذكار الصباح", "Morning Adhkar"),
    EVENING_ADHKAR("evening_adhkar", "أذكار المساء", "Evening Adhkar"),
    DAILY_ADHKAR("daily_adhkar", "الأذكار اليومية", "Daily Adhkar"),
    ISLAMIC_DUAS("islamic_duas", "الأدعية الإسلامية", "Islamic Duas"),
    HADITH("hadith", "الأحاديث النبوية", "Hadith"),
    AUDIO_RECITATIONS("audio_recitations", "التلاوات الصوتية", "Audio Recitations"),
    ADHAN_RECORDINGS("adhan_recordings", "تسجيلات الأذان", "Adhan Recordings"),
    ISLAMIC_CALENDAR("islamic_calendar", "التقويم الهجري", "Islamic Calendar"),
    DAILY_VERSES("daily_verses", "آيات اليوم", "Daily Verses"),
    DAILY_HADITH("daily_hadith", "أحاديث اليوم", "Daily Hadith"),
    NOTIFICATIONS("notifications", "قوالب الإشعارات", "Notifications"),
    EDUCATIONAL_ARTICLES("educational_articles", "المقالات التعليمية", "Educational Articles"),
    ISLAMIC_EVENTS("islamic_events", "المناسبات الإسلامية", "Islamic Events"),
    MOSQUE_INFO("mosque_info", "بيانات المساجد", "Mosque Information");

    companion object {
        fun fromKey(key: String?): CmsContentCategory =
            entries.firstOrNull { it.key == key } ?: MORNING_ADHKAR
    }
}

@Keep
@IgnoreExtraProperties
data class UserAccountDoc(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = "USER",
    val status: String = "ACTIVE",
    val verified: Boolean = false,
    val verifiedBadgeLabel: String = "",
    val preferredLanguage: String = "ar",
    val cityName: String = "Makkah",
    val cityNameAr: String = "مكة المكرمة",
    val latitude: Double = 21.4225,
    val longitude: Double = 39.8262,
    val adhkarCompleted: Long = 0L,
    val quranVersesRead: Long = 0L,
    val audioPlays: Long = 0L,
    val tasbihCount: Long = 0L,
    val appVersion: String = "",
    val appVersionCode: Long = 0L,
    val deviceModel: String = "",
    val osApiLevel: Long = 0L,
    @ServerTimestamp val lastActiveAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminRoleDoc(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val role: String = "ADMIN",
    val permissions: List<String> = emptyList(),
    val active: Boolean = true,
    val grantedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CmsContentDoc(
    @DocumentId val id: String = "",
    val category: String = CmsContentCategory.MORNING_ADHKAR.key,
    val subCategory: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val bodyAr: String = "",
    val bodyEn: String = "",
    val transliteration: String = "",
    val sourceAr: String = "",
    val sourceEn: String = "",
    val gradingAr: String = "صحيح",
    val gradingEn: String = "Sahih",
    val repetitionCount: Int = 1,
    val audioUrl: String = "",
    val status: String = CmsWorkflowStatus.DRAFT.key,
    val version: Int = 1,
    val scheduledAtMillis: Long = 0L,
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CmsRevisionDoc(
    @DocumentId val id: String = "",
    val contentId: String = "",
    val version: Int = 1,
    val status: String = CmsWorkflowStatus.DRAFT.key,
    val bodyAr: String = "",
    val bodyEn: String = "",
    val sourceAr: String = "",
    val repetitionCount: Int = 1,
    val changeSummary: String = "",
    val editorUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GlobalAppConfigDoc(
    @DocumentId val id: String = "global",
    val appNameAr: String = "نور",
    val appNameEn: String = "NOOR",
    val themePreset: String = "emerald_gold",
    val defaultLanguage: String = "ar",
    val supportedLanguages: List<String> = listOf("ar", "en"),
    val maintenanceMode: Boolean = false,
    val maintenanceMessageAr: String = "نقوم حالياً بتحديثات مجدولة لتحسين تجربة نور. سنعود قريباً بإذن الله.",
    val maintenanceMessageEn: String = "NOOR is undergoing scheduled maintenance to serve you better. We will be back shortly.",
    val minSupportedVersion: String = NoorPlatformConstants.APP_VERSION_NAME,
    val forceUpdateEnabled: Boolean = false,
    val updateChannelUrl: String = NoorPlatformConstants.DEFAULT_UPDATE_CHANNEL_URL,
    val updateMessageAr: String = "يتوفر إصدار جديد ومهم من تطبيق نور! لا يمكن تشغيل هذه النسخة القديمة — يرجى التحديث فوراً من قناة تيليجرام الرسمية للمتابعة.",
    val updateMessageEn: String = "A mandatory new version of NOOR is available! This older version cannot run — please update immediately from our official Telegram channel to continue.",
    val founderName: String = NoorPlatformConstants.FOUNDER_NAME,
    val founderTitleAr: String = NoorPlatformConstants.FOUNDER_TITLE_AR,
    val founderTitleEn: String = NoorPlatformConstants.FOUNDER_TITLE_EN,
    val founderProjectAr: String = NoorPlatformConstants.FOUNDER_PROJECT_AR,
    val founderProjectEn: String = NoorPlatformConstants.FOUNDER_PROJECT_EN,
    val founderBioAr: String = NoorPlatformConstants.FOUNDER_BIO_AR,
    val founderBioEn: String = NoorPlatformConstants.FOUNDER_BIO_EN,
    val supportEmail: String = NoorPlatformConstants.SUPPORT_EMAIL,
    val supportWhatsApp: String = NoorPlatformConstants.SUPPORT_WHATSAPP,
    val supportTelegram: String = NoorPlatformConstants.SUPPORT_TELEGRAM,
    val featureQuranEnabled: Boolean = true,
    val featureMushafImagesEnabled: Boolean = true,
    val featureAudioEnabled: Boolean = true,
    val featureMemorizationEnabled: Boolean = true,
    val featureListeningAssessmentEnabled: Boolean = true,
    val featureKhatmahEnabled: Boolean = true,
    val featureFastingEnabled: Boolean = true,
    val featureDailyWirdEnabled: Boolean = true,
    val featureNotificationsEnabled: Boolean = true,
    val featureAdsEnabled: Boolean = true,
    val featureMosquesEnabled: Boolean = true,
    val featureQiblaEnabled: Boolean = true,
    val featureCalendarEnabled: Boolean = true,
    // Live Super Admin Visual, Transparency, Effects & Expanded Ecosystem Controls
    val glassOpacity: Double = 0.85,
    val effectsStarlightEnabled: Boolean = true,
    val effectsAuroraEnabled: Boolean = true,
    val effects3DSplashEnabled: Boolean = true,
    val effectsIntensity: Double = 1.0,
    val featureEcosystemHubEnabled: Boolean = true,
    val featureCosmicGlobeEnabled: Boolean = true,
    val featureCalligraphyEnabled: Boolean = true,
    val featureSanctuaryAudioEnabled: Boolean = true,
    val featureAstrolabeEnabled: Boolean = true,
    val featureSoulRemedyEnabled: Boolean = true,
    val featureMiraclesProphetsEnabled: Boolean = true,
    val featureQuranUniverseEnabled: Boolean = true,
    val featureIrabSarfEnabled: Boolean = true,
    val featureHaramainLiveEnabled: Boolean = true,
    val featureZakatMirathEnabled: Boolean = true,
    val featureMutashabihatSeerahEnabled: Boolean = true,
    // Super Admin Pro Controls: Live External App Icon, Launch Animation, Seasonal Mode, Urgent Ticker & Tajweed Studio
    val launcherIconPreset: String = "classic_emerald",
    val launchSplashAnimationStyle: String = "auto_icon",
    val seasonalEventMode: String = "none",
    val urgentTickerEnabled: Boolean = false,
    val urgentTickerAr: String = "",
    val urgentTickerEn: String = "",
    val featureTajweedCoachEnabled: Boolean = true,
    val featureVoiceClarityMeterEnabled: Boolean = true,
    val uiShapeStyle: String = "liquid_glass",
    val icon3dShapeStyle: String = "emerald_gold_pack_3d",
    val adminThemePreset: String = "celestial_glass",
    val adminCardStyle: String = "glass_pill",
    val defaultCalcMethod: String = "umm_al_qura",
    val defaultReciterId: String = "yasser_dosari",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppAnnouncementDoc(
    @DocumentId val id: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val bodyAr: String = "",
    val bodyEn: String = "",
    val kind: String = "GENERAL",
    val active: Boolean = true,
    val scheduledAtMillis: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicketDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val userName: String = "",
    val ticketType: String = "SUPPORT",
    val subject: String = "",
    val message: String = "",
    val status: String = "OPEN",
    val adminReply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserReportDoc(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "content",
    val targetId: String = "",
    val reason: String = "",
    val status: String = "PENDING",
    val resolutionNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLogDoc(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val category: String = "SYSTEM",
    val severity: String = "INFO",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyAnalyticsDoc(
    @DocumentId val id: String = "",
    val dateKey: String = "",
    val activeUsers: Long = 0L,
    val newRegistrations: Long = 0L,
    val quranVersesRead: Long = 0L,
    val adhkarCompleted: Long = 0L,
    val audioPlays: Long = 0L,
    val tasbihTaps: Long = 0L,
    val sectionHomeHits: Long = 0L,
    val sectionQuranHits: Long = 0L,
    val sectionAdhkarHits: Long = 0L,
    val sectionAudioHits: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Strictly allowed placements for Administrative Advertisement Cards.
 * Ads are NEVER permitted inside Quran reading, recitation, memorization (Hifz), or Prayer Times.
 */
enum class AdPlacement(val key: String, val labelAr: String, val labelEn: String) {
    HOME("HOME", "الشاشة الرئيسية", "Home Screen"),
    ECOSYSTEM_HUB("ECOSYSTEM_HUB", "مركز منظومة نور", "NOOR Ecosystem Hub"),
    AUDIO_LIBRARY("AUDIO_LIBRARY", "مكتبة الصوتيات", "Audio Library");

    companion object {
        private val FORBIDDEN_ROUTE_TOKENS = setOf(
            "quran", "mushaf", "recitation", "hifz", "memorization", "prayer", "prayers", "adhan"
        )

        fun fromKey(key: String?): AdPlacement =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: HOME

        fun isAllowedPlacement(placementKey: String?): Boolean =
            entries.any { it.key.equals(placementKey, ignoreCase = true) }

        fun isForbiddenScreenRoute(routeOrScreenName: String): Boolean {
            val lower = routeOrScreenName.lowercase()
            return FORBIDDEN_ROUTE_TOKENS.any { token -> lower.contains(token) }
        }
    }
}

object NoorSecurityValidators {
    /**
     * Validates an optional external destination URL for advertisement cards or links.
     * Empty string is allowed (informational card without external link).
     * Non-empty URLs MUST strictly use https:// and must not contain control chars or javascript:.
     */
    fun isSafeOptionalHttpsUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return true
        if (trimmed.length > 500) return false
        if (!trimmed.startsWith("https://", ignoreCase = true)) return false
        val hostPart = trimmed.substringAfter("https://", "").substringBefore("/")
        if (hostPart.isBlank() || !hostPart.contains(".") || hostPart.contains(" ")) return false
        if (trimmed.any { it.isISOControl() }) return false
        return true
    }

    /**
     * Validates an optional image URI/URL (either https:// or local content:// / file:// from Photo Picker).
     */
    fun isSafeOptionalImageUri(uriOrUrl: String): Boolean {
        val trimmed = uriOrUrl.trim()
        if (trimmed.isEmpty()) return true
        if (trimmed.length > 600) return false
        if (trimmed.any { it.isISOControl() }) return false
        return trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("content://", ignoreCase = true) ||
            trimmed.startsWith("file://", ignoreCase = true)
    }
}

@Keep
@IgnoreExtraProperties
data class AdCardDoc(
    @DocumentId val id: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val descriptionAr: String = "",
    val descriptionEn: String = "",
    val imageUrl: String = "",
    val destinationUrl: String = "",
    val placement: String = AdPlacement.HOME.key,
    val enabled: Boolean = true,
    val startAtMillis: Long = 0L,
    val endAtMillis: Long = 0L,
    val displayOrder: Int = 1,
    val impressionsCount: Long = 0L,
    val clicksCount: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isCurrentlyActive(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (!enabled) return false
        if (!AdPlacement.isAllowedPlacement(placement)) return false
        if (startAtMillis > 0L && nowMillis < startAtMillis) return false
        if (endAtMillis > 0L && nowMillis > endAtMillis) return false
        return true
    }
}

enum class AdminMessageType(val key: String, val labelAr: String, val labelEn: String) {
    SYSTEM("SYSTEM", "تنبيه نظام", "System"),
    MAINTENANCE("MAINTENANCE", "صيانة", "Maintenance"),
    FEATURE_UPDATE("FEATURE_UPDATE", "تحديث ميزة", "Feature Update"),
    REMINDER("REMINDER", "تذكير", "Reminder"),
    EDUCATIONAL("EDUCATIONAL", "رسالة تعليمية", "Educational"),
    DIRECT("DIRECT", "رسالة مباشرة", "Direct Message");

    companion object {
        fun fromKey(key: String?): AdminMessageType =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: SYSTEM
    }
}

enum class AdminMessagePriority(val key: String, val labelAr: String, val labelEn: String) {
    LOW("LOW", "منخفضة", "Low"),
    NORMAL("NORMAL", "عادية", "Normal"),
    HIGH("HIGH", "مرتفعة", "High"),
    URGENT("URGENT", "عاجلة", "Urgent");

    companion object {
        fun fromKey(key: String?): AdminMessagePriority =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: NORMAL
    }
}

@Keep
@IgnoreExtraProperties
data class AdminMessageDoc(
    @DocumentId val id: String = "",
    val targetType: String = "ALL", // ALL, GROUP, USER
    val targetGroup: String = "ALL", // ALL, ACTIVE, VERIFIED, ADMINS
    val targetUserUid: String = "",
    val targetUserEmail: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val bodyAr: String = "",
    val bodyEn: String = "",
    val messageType: String = AdminMessageType.SYSTEM.key,
    val priority: String = AdminMessagePriority.NORMAL.key,
    val imageUrl: String = "",
    val scheduledAtMillis: Long = 0L,
    val active: Boolean = true,
    val readByUids: List<String> = emptyList(),
    val createdBy: String = "",
    val createdByEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomReciterDoc(
    @DocumentId val id: String = "",
    val nameAr: String = "",
    val nameEn: String = "",
    val styleAr: String = "مرتّل خاص",
    val styleEn: String = "Custom Recitation",
    val surahTitleAr: String = "تلاوة مختارة",
    val surahTitleEn: String = "Featured Recitation",
    val surahNumber: Int = 1,
    val audioUrl: String = "",
    val fileName: String = "",
    val addedBy: String = "",
    val addedByEmail: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CompetitionDoc(
    @DocumentId val id: String = "",
    val titleAr: String = "",
    val titleEn: String = "",
    val subtitleAr: String = "",
    val subtitleEn: String = "",
    val prizeAr: String = "",
    val prizeEn: String = "",
    val winnersCount: Int = 3,
    val rankRewards: List<String> = emptyList(),
    val category: String = "MIXED_SCHOLARS",
    val difficulty: String = "SCHOLAR",
    val questionCount: Int = 12,
    val passThreshold: Int = 80,
    val secondsPerQuestion: Int = 22,
    val maxHearts: Int = 3,
    val active: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CompetitionEntryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val contestantName: String = "",
    val phoneNumber: String = "",
    val contestantEmail: String = "",
    val city: String = "",
    val competitionId: String = "",
    val competitionTitleAr: String = "",
    val category: String = "MIXED_SCHOLARS",
    val difficulty: String = "HARD",
    val scorePercent: Int = 0,
    val correctCount: Int = 0,
    val totalQuestions: Int = 10,
    val passThreshold: Int = 75,
    val resultStatus: String = "FAILED", // PASSED | FAILED
    val gradeLabelAr: String = "",
    val durationSeconds: Int = 0,
    val pointsEarned: Int = 0,
    val adminAwardStatus: String = "PENDING", // PENDING | APPROVED | WINNER | DISQUALIFIED
    val awardRank: Int = 0, // 0 = unranked, 1..20 = crowned winner rank
    val awardRewardText: String = "",
    val adminNote: String = "",
    @ServerTimestamp val submittedAt: Timestamp? = null,
    @ServerTimestamp val reviewedAt: Timestamp? = null
)

/**
 * PII-free public leaderboard projection stored in `/competition_leaderboard/{entryId}`.
 * Explicitly omits `phoneNumber`, `contestantEmail`, and `userId` so Honor Roll readers never receive contestant PII.
 */
@Keep
@IgnoreExtraProperties
data class CompetitionLeaderboardDoc(
    @DocumentId val id: String = "",
    val competitionId: String = "",
    val competitionTitleAr: String = "",
    val category: String = "MIXED_SCHOLARS",
    val difficulty: String = "HARD",
    val contestantName: String = "",
    val city: String = "",
    val scorePercent: Int = 0,
    val pointsEarned: Int = 0,
    val durationSeconds: Int = 0,
    val gradeLabelAr: String = "",
    val resultStatus: String = "PASSED",
    val adminAwardStatus: String = "PENDING",
    val awardRank: Int = 0,
    val awardRewardText: String = "",
    @ServerTimestamp val submittedAt: Timestamp? = null,
    @ServerTimestamp val reviewedAt: Timestamp? = null
) {
    fun toEntryProjection(): CompetitionEntryDoc = CompetitionEntryDoc(
        id = id,
        userId = "",
        contestantName = contestantName,
        phoneNumber = "",
        contestantEmail = "",
        city = city,
        competitionId = competitionId,
        competitionTitleAr = competitionTitleAr,
        category = category,
        difficulty = difficulty,
        scorePercent = scorePercent,
        correctCount = 0,
        totalQuestions = 10,
        passThreshold = 75,
        resultStatus = resultStatus,
        gradeLabelAr = gradeLabelAr,
        durationSeconds = durationSeconds,
        pointsEarned = pointsEarned,
        adminAwardStatus = adminAwardStatus,
        awardRank = awardRank,
        awardRewardText = awardRewardText,
        adminNote = "",
        submittedAt = submittedAt,
        reviewedAt = reviewedAt
    )
}

@Keep
@IgnoreExtraProperties
data class SharedKhatmRoomDoc(
    @DocumentId val id: String = "",
    val inviteCode: String = "",
    val titleAr: String = "",
    val dedicationAr: String = "",
    val creatorUid: String = "",
    val creatorName: String = "",
    val juzStatus: Map<String, String> = emptyMap(), // "1".."30" -> "OPEN" | "CLAIMED" | "COMPLETED"
    val juzHolderUid: Map<String, String> = emptyMap(),
    val juzHolderName: Map<String, String> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val completedJuzCount: Int
        get() = (1..30).count { juzStatus[it.toString()] == "COMPLETED" }

    val claimedJuzCount: Int
        get() = (1..30).count { juzStatus[it.toString()] == "CLAIMED" }

    val progressPercent: Int
        get() = ((completedJuzCount * 100) / 30).coerceIn(0, 100)

    val participantCount: Int
        get() = (juzHolderUid.values.filter { it.isNotBlank() } + listOf(creatorUid).filter { it.isNotBlank() })
            .distinct()
            .size

    companion object {
        private val CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

        fun normalizeInviteCode(raw: String): String =
            raw.trim().uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(10)

        fun generateInviteCode(): String {
            val rnd = java.security.SecureRandom()
            return buildString(6) {
                append("NR")
                repeat(4) {
                    append(CODE_CHARS[rnd.nextInt(CODE_CHARS.length)])
                }
            }
        }
    }
}

/**
 * Semantic version gate enforcing mandatory updates from the official Telegram channel (https://t.me/Noor_ui).
 * Automatically checks the real installed APK version and immediately dismisses the gate
 * as soon as the user updates to a version >= minSupportedVersion (never gets stuck!).
 */
object AppVersionGate {

    /**
     * Converts Arabic-Indic (٠-٩) / Eastern Arabic (۰-۹) digits to ASCII 0-9,
     * converts commas / Arabic decimal separators to '.', removes 'v'/'V' prefixes
     * and trailing metadata, and returns a clean canonical dotted version like "4.2.7".
     */
    fun normalizeVersionString(raw: String?): String {
        val input = raw?.trim().orEmpty()
        if (input.isBlank()) return ""
        val asciiDigits = buildString(input.length) {
            for (ch in input) {
                when (ch) {
                    in '٠'..'٩' -> append(('0'.code + (ch.code - '٠'.code)).toChar())
                    in '۰'..'۹' -> append(('0'.code + (ch.code - '۰'.code)).toChar())
                    ',', '،', '٫', '_' -> append('.')
                    else -> append(ch)
                }
            }
        }
        val stripped = asciiDigits
            .trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("-")
            .substringBefore("+")
            .substringBefore("(")
            .trim()

        val segments = stripped
            .split(".")
            .mapNotNull { seg ->
                val digits = seg.filter { it in '0'..'9' }
                digits.toIntOrNull()
            }
        if (segments.isEmpty()) return ""
        return segments.joinToString(".")
    }

    fun parseVersionSegments(version: String): List<Int> {
        val normalized = normalizeVersionString(version)
        if (normalized.isBlank()) return listOf(0, 0, 0)
        return normalized.split(".").map { it.toIntOrNull() ?: 0 }.let { parts ->
            if (parts.isEmpty()) listOf(0, 0, 0) else parts
        }
    }

    /**
     * Resolves the true installed app version by checking Android's PackageManager versionName,
     * BuildConfig.VERSION_NAME, and NoorPlatformConstants.APP_VERSION_NAME, picking the highest valid version.
     */
    fun resolveInstalledVersion(context: android.content.Context): String {
        val candidates = buildList {
            val pkgVer = runCatching {
                val info = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    context.packageManager.getPackageInfo(
                        context.packageName,
                        android.content.pm.PackageManager.PackageInfoFlags.of(0)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    context.packageManager.getPackageInfo(context.packageName, 0)
                }
                normalizeVersionString(info.versionName)
            }.getOrNull().orEmpty()
            if (pkgVer.isNotBlank()) add(pkgVer)

            val buildVer = normalizeVersionString(com.example.BuildConfig.VERSION_NAME)
            if (buildVer.isNotBlank()) add(buildVer)

            val constVer = normalizeVersionString(NoorPlatformConstants.APP_VERSION_NAME)
            if (constVer.isNotBlank()) add(constVer)
        }
        if (candidates.isEmpty()) return NoorPlatformConstants.APP_VERSION_NAME
        return candidates.maxWith { a, b -> compareVersions(a, b) }
    }

    fun resolveInstalledVersionCode(context: android.content.Context): Long {
        val pkgCode = runCatching {
            val info = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    android.content.pm.PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                info.versionCode.toLong()
            }
        }.getOrDefault(0L)
        return maxOf(pkgCode, com.example.BuildConfig.VERSION_CODE.toLong())
    }

    /**
     * Compares two semantic version strings (e.g. "4.2.6" vs "4.2.7" or "٤٫٢٫٧").
     * Returns negative if [current] < [minimum], 0 if equal, positive if [current] > [minimum].
     */
    fun compareVersions(current: String, minimum: String): Int {
        val a = parseVersionSegments(current)
        val b = parseVersionSegments(minimum)
        val maxLen = maxOf(a.size, b.size)
        for (i in 0 until maxLen) {
            val av = a.getOrElse(i) { 0 }
            val bv = b.getOrElse(i) { 0 }
            if (av != bv) return av.compareTo(bv)
        }
        return 0
    }

    /**
     * Returns true ONLY when the installed [currentVersion] is strictly older than [config.minSupportedVersion].
     * Once the user updates to a version >= minSupportedVersion, this ALWAYS returns false automatically
     * even if forceUpdateEnabled was left ON in Firestore!
     */
    fun isForceUpdateRequired(
        currentVersion: String,
        config: GlobalAppConfigDoc
    ): Boolean {
        val minVer = normalizeVersionString(config.minSupportedVersion)
        if (minVer.isNotBlank()) {
            return compareVersions(currentVersion, minVer) < 0
        }
        return false
    }

    fun resolveSafeUpdateUrl(rawUrl: String?): String {
        val trimmed = rawUrl?.trim().orEmpty()
        return if (trimmed.isNotEmpty() && NoorSecurityValidators.isSafeOptionalHttpsUrl(trimmed)) {
            trimmed
        } else {
            NoorPlatformConstants.DEFAULT_UPDATE_CHANNEL_URL
        }
    }
}

/**
 * Private per-user cloud persistence model for Duolingo-style prayer & Sunnah flame streaks.
 * Stored strictly under `/users/{uid}/worship_streak/state`.
 */
@Keep
@IgnoreExtraProperties
data class WorshipStreakCloudDoc(
    val userId: String = "",
    val currentPrayerStreak: Int = 0,
    val bestPrayerStreak: Int = 0,
    val lastPrayerActiveDay: String = "",
    val sunnahDayKey: String = "",
    val sunnahCompletedMask: Int = 0,
    val sunnahStreakDays: Int = 0,
    val sunnahBestStreakDays: Int = 0,
    val sunnahLifetimeActs: Int = 0,
    val sunnahLastFullDay: String = "",
    val recentPrayerDays: Map<String, Int> = emptyMap(),
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class ComputedConsecutiveStreak(
    val currentStreak: Int,
    val bestStreak: Int,
    val lastActiveDay: String
)

/**
 * Pure Duolingo-style consecutive day streak calculator using noon-normalized Gregorian dates
 * so DST shifts never break or double-count a day.
 */
object WorshipStreakCalculator {
    private const val ONE_DAY_MS = 86_400_000L

    private fun dateFormat(): java.text.SimpleDateFormat =
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
            isLenient = false
        }

    fun todayKey(nowMillis: Long = System.currentTimeMillis()): String =
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date(nowMillis))

    fun parseDayNoonMillis(dayKey: String): Long? {
        if (dayKey.length != 10) return null
        return runCatching {
            val parsed = dateFormat().parse(dayKey) ?: return null
            val cal = java.util.Calendar.getInstance().apply {
                time = parsed
                set(java.util.Calendar.HOUR_OF_DAY, 12)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            cal.timeInMillis
        }.getOrNull()
    }

    fun daysBetween(olderDayKey: String, newerDayKey: String): Int? {
        val older = parseDayNoonMillis(olderDayKey) ?: return null
        val newer = parseDayNoonMillis(newerDayKey) ?: return null
        return kotlin.math.round((newer - older).toDouble() / ONE_DAY_MS.toDouble()).toInt()
    }

    fun previousDayKey(dayKey: String): String {
        val noon = parseDayNoonMillis(dayKey) ?: return ""
        val cal = java.util.Calendar.getInstance().apply {
            timeInMillis = noon
            add(java.util.Calendar.DAY_OF_YEAR, -1)
        }
        return dateFormat().format(cal.time)
    }

    fun encodePrayerMask(
        fajr: Boolean,
        dhuhr: Boolean,
        asr: Boolean,
        maghrib: Boolean,
        isha: Boolean
    ): Int {
        var mask = 0
        if (fajr) mask = mask or (1 shl 0)
        if (dhuhr) mask = mask or (1 shl 1)
        if (asr) mask = mask or (1 shl 2)
        if (maghrib) mask = mask or (1 shl 3)
        if (isha) mask = mask or (1 shl 4)
        return mask and 31
    }

    /**
     * Computes consecutive daily streak using Duolingo semantics:
     * - Today active -> counts backward from today.
     * - Only yesterday active -> keeps flame alive until midnight waiting for today.
     * - Full calendar day missed -> active flame resets to 0 while bestStreak is preserved.
     */
    fun computeConsecutiveStreaks(
        activeDayKeys: Set<String>,
        todayKey: String = todayKey(),
        cloudCurrentStreak: Int = 0,
        cloudBestStreak: Int = 0,
        cloudLastActiveDay: String = ""
    ): ComputedConsecutiveStreak {
        val validSorted = activeDayKeys.filter { parseDayNoonMillis(it) != null }.sorted()
        val activeSet = validSorted.toHashSet()
        val yesterdayKey = previousDayKey(todayKey)

        var best = 0
        var run = 0
        var prev: String? = null
        for (day in validSorted) {
            if (prev != null && daysBetween(prev, day) == 1) {
                run += 1
            } else {
                run = 1
            }
            if (run > best) best = run
            prev = day
        }

        val anchor = when {
            activeSet.contains(todayKey) -> todayKey
            yesterdayKey.isNotEmpty() && activeSet.contains(yesterdayKey) -> yesterdayKey
            else -> ""
        }

        var current = 0
        if (anchor.isNotEmpty()) {
            var cursor = anchor
            while (cursor.isNotEmpty() && activeSet.contains(cursor)) {
                current += 1
                cursor = previousDayKey(cursor)
            }
        }

        val cloudAlive = cloudLastActiveDay.isNotBlank() &&
            (daysBetween(cloudLastActiveDay, todayKey) ?: Int.MAX_VALUE) in 0..1
        if (current == 0 && cloudAlive && cloudCurrentStreak > 0) {
            current = cloudCurrentStreak
        } else if (cloudAlive && cloudCurrentStreak > current) {
            current = cloudCurrentStreak
        }

        val effectiveBest = maxOf(best, current, cloudBestStreak, cloudCurrentStreak)
        val lastActive = listOfNotNull(
            validSorted.lastOrNull(),
            cloudLastActiveDay.takeIf { it.isNotBlank() && parseDayNoonMillis(it) != null }
        ).maxOrNull().orEmpty()

        return ComputedConsecutiveStreak(
            currentStreak = current.coerceIn(0, 100_000),
            bestStreak = effectiveBest.coerceIn(0, 100_000),
            lastActiveDay = lastActive.take(16)
        )
    }
}
