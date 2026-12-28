package com.example.domain.rewards

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.example.data.analytics.AppOpenChronicleTracker
import com.example.domain.certificates.CertificateCategory
import com.example.domain.certificates.CertificateTheme
import com.example.viewmodel.StatsSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest

enum class RewardRarity(val labelAr: String, val labelEn: String, val accentHex: Long) {
    ROYAL(labelAr = "ملكي نادر", labelEn = "Royal Rare", accentHex = 0xFFE6C27AL),
    LEGENDARY(labelAr = "أسطوري", labelEn = "Legendary", accentHex = 0xFF38BDF8L),
    SADAQAH(labelAr = "أثر جاري", labelEn = "Ongoing Impact", accentHex = 0xFF2DD4A0L)
}

enum class RewardGiftType(val labelAr: String, val labelEn: String) {
    THEME(labelAr = "ثيم حصري", labelEn = "Exclusive Theme"),
    BADGE(labelAr = "شارة لقب", labelEn = "Honor Badge"),
    CERTIFICATE(labelAr = "شهادة ملكية", labelEn = "Royal Certificate"),
    SADAQAH_CARD(labelAr = "بطاقة أجر جارية", labelEn = "Sadaqah Card"),
    AMBIENT_GIFT(labelAr = "هالة وأيقونة فاخرة", labelEn = "Luxury Aura"),
    ADMIN_SURPRISE(labelAr = "هدية الإدارة", labelEn = "Admin Surprise")
}

enum class MissionMetricKey(val labelAr: String, val labelEn: String) {
    DAWN_OPENS("فتحات الفجر", "Dawn Opens"),
    ADHKAR("الأذكار المكتملة", "Adhkar Completed"),
    QURAN_VERSES("الآيات المقروءة", "Quran Verses"),
    TASBIH("التسبيحات", "Tasbih Taps"),
    STREAK_DAYS("أيام الاستمرار", "Streak Days"),
    PRAYERS_LOGGED("الصلوات المسجّلة", "Prayers Logged"),
    TOTAL_OPENS("مرات فتح التطبيق", "App Opens"),
    INSTANT("هدية فورية", "Instant Gift")
}

enum class RoyalVaultThemePreset(
    val key: String,
    val titleAr: String,
    val titleEn: String,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val accent: Color,
    val cardTint: Color,
    val certTheme: CertificateTheme
) {
    EMERALD_CLASSIC(
        key = "emerald_classic",
        titleAr = "زمرد نور الأصيل",
        titleEn = "Classic Emerald",
        bgTop = Color(0xFF06251C),
        bgMid = Color(0xFF031712),
        bgBottom = Color(0xFF020C0A),
        accent = Color(0xFFE6C27A),
        cardTint = Color(0xFF0C2A21),
        certTheme = CertificateTheme.EMERALD_ROYAL
    ),
    DAWN_HORIZON(
        key = "dawn_horizon",
        titleAr = "أفق الفجر الملكي",
        titleEn = "Royal Dawn Horizon",
        bgTop = Color(0xFF0F2B47),
        bgMid = Color(0xFF091B30),
        bgBottom = Color(0xFF040B16),
        accent = Color(0xFF7DD3FC),
        cardTint = Color(0xFF102840),
        certTheme = CertificateTheme.IMPERIAL_SAPPHIRE
    ),
    KISWA_GOLD(
        key = "kiswa_gold",
        titleAr = "الكسوة الذهبية",
        titleEn = "Kiswa Obsidian Gold",
        bgTop = Color(0xFF1C1810),
        bgMid = Color(0xFF110E09),
        bgBottom = Color(0xFF070604),
        accent = Color(0xFFF3CF7A),
        cardTint = Color(0xFF1F1A11),
        certTheme = CertificateTheme.KAABA_OBSIDIAN
    ),
    HARAM_MARBLE(
        key = "haram_marble",
        titleAr = "رخام الحرم الليلي",
        titleEn = "Haram Night Marble",
        bgTop = Color(0xFF132224),
        bgMid = Color(0xFF0A1417),
        bgBottom = Color(0xFF04090B),
        accent = Color(0xFF5EEAD4),
        cardTint = Color(0xFF122629),
        certTheme = CertificateTheme.EMERALD_ROYAL
    )
}

data class RoyalMissionDefinition(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val rewardTitleAr: String,
    val rewardTitleEn: String,
    val founderNoteAr: String,
    val founderNoteEn: String,
    val metricKey: MissionMetricKey,
    val targetValue: Int,
    val giftType: RewardGiftType,
    val rarity: RewardRarity,
    val unlockThemeKey: String = "",
    val unlockBadgeAr: String = "",
    val unlockBadgeEn: String = "",
    val certCategory: CertificateCategory = CertificateCategory.ADHKAR_STREAK,
    val actionRouteKey: String = "home",
    val isAdminDrop: Boolean = false
)

data class ClaimedRewardRecord(
    val missionId: String,
    val claimedAtMs: Long,
    val serialCode: String
)

data class AdminGiftDropConfig(
    val enabled: Boolean = false,
    val id: String = "admin_drop_1",
    val titleAr: String = "هدية الفجر الخاصة",
    val titleEn: String = "Special Dawn Gift",
    val rewardTitleAr: String = "وسام ومباركة فريق نور",
    val rewardTitleEn: String = "NOOR Team Honor Gift",
    val founderNoteAr: String = "تقديراً لمداومتك على الخير والذكر في نور.",
    val founderNoteEn: String = "In appreciation of your constancy in remembrance.",
    val metricKey: MissionMetricKey = MissionMetricKey.INSTANT,
    val targetValue: Int = 1,
    val badgeTitleAr: String = "ضيف الشرف",
    val badgeTitleEn: String = "Guest of Honor",
    val publishedAtMs: Long = 0L
)

data class RoyalVaultState(
    val claims: Map<String, ClaimedRewardRecord> = emptyMap(),
    val equippedThemeKey: String = RoyalVaultThemePreset.EMERALD_CLASSIC.key,
    val equippedBadgeAr: String = "",
    val equippedBadgeEn: String = "",
    val sadaqahHonoreeName: String = "",
    val adminDrop: AdminGiftDropConfig = AdminGiftDropConfig()
) {
    val activeTheme: RoyalVaultThemePreset
        get() = RoyalVaultThemePreset.entries.firstOrNull { it.key == equippedThemeKey }
            ?: RoyalVaultThemePreset.EMERALD_CLASSIC

    val latestClaimedAtMs: Long
        get() = claims.values.maxOfOrNull { it.claimedAtMs } ?: 0L
}

data class MissionProgressSnapshot(
    val mission: RoyalMissionDefinition,
    val currentValue: Int,
    val isUnlocked: Boolean,
    val claimRecord: ClaimedRewardRecord?
) {
    val progressFraction: Float
        get() = if (mission.targetValue <= 0) 1f
        else (currentValue.toFloat() / mission.targetValue.toFloat()).coerceIn(0f, 1f)

    val isClaimed: Boolean get() = claimRecord != null
    val isReadyToOpen: Boolean get() = isUnlocked && !isClaimed
}

/**
 * Real, persistent Royal Rewards Vault Engine.
 * Tracks mission completion strictly from genuine worship metrics and lifecycle opens.
 * Zero mock data or fake completion states.
 */
object RoyalRewardsVaultEngine {

    const val CLOUD_DROP_DOC_ID = "royal_gift_drop_live"
    const val CLOUD_PAYLOAD_PREFIX = "NOOR_GIFT_V1|"
    const val MAX_STORED_CLAIMS = 40

    private const val PREFS_NAME = "noor_royal_rewards_vault"
    private const val KEY_CLAIMS = "claims_v1"
    private const val KEY_THEME = "equipped_theme_v1"
    private const val KEY_BADGE_AR = "equipped_badge_ar_v1"
    private const val KEY_BADGE_EN = "equipped_badge_en_v1"
    private const val KEY_HONOREE = "sadaqah_honoree_v1"

    private const val KEY_DROP_ENABLED = "drop_enabled_v1"
    private const val KEY_DROP_ID = "drop_id_v1"
    private const val KEY_DROP_TITLE_AR = "drop_title_ar_v1"
    private const val KEY_DROP_TITLE_EN = "drop_title_en_v1"
    private const val KEY_DROP_REWARD_AR = "drop_reward_ar_v1"
    private const val KEY_DROP_REWARD_EN = "drop_reward_en_v1"
    private const val KEY_DROP_NOTE_AR = "drop_note_ar_v1"
    private const val KEY_DROP_NOTE_EN = "drop_note_en_v1"
    private const val KEY_DROP_METRIC = "drop_metric_v1"
    private const val KEY_DROP_TARGET = "drop_target_v1"
    private const val KEY_DROP_BADGE_AR = "drop_badge_ar_v1"
    private const val KEY_DROP_BADGE_EN = "drop_badge_en_v1"
    private const val KEY_DROP_PUB_MS = "drop_pub_ms_v1"

    private val lock = Any()
    @Volatile private var loaded = false

    private val _state = MutableStateFlow(RoyalVaultState())
    val state: StateFlow<RoyalVaultState> = _state.asStateFlow()

    val coreMissions: List<RoyalMissionDefinition> = listOf(
        RoyalMissionDefinition(
            id = "dawn_seeker",
            titleAr = "نور الفجر المبكّر",
            titleEn = "Dawn Seeker",
            subtitleAr = "افتح التطبيق 3 مرات وقت السحر أو الفجر (3–6 صباحاً)",
            subtitleEn = "Open NOOR 3 times during dawn hours (3–6 AM)",
            rewardTitleAr = "ثيم «أفق الفجر الملكي» + وسام صاحب الفجر",
            rewardTitleEn = "Royal Dawn Horizon Theme + Dawn Badge",
            founderNoteAr = "بارك الله لك في بكورك، من صلى الفجر في جماعة فهو في ذمة الله.",
            founderNoteEn = "Blessed are the early risers who seek light before sunrise.",
            metricKey = MissionMetricKey.DAWN_OPENS,
            targetValue = 3,
            giftType = RewardGiftType.THEME,
            rarity = RewardRarity.LEGENDARY,
            unlockThemeKey = RoyalVaultThemePreset.DAWN_HORIZON.key,
            unlockBadgeAr = "صاحب الفجر",
            unlockBadgeEn = "Dawn Keeper",
            certCategory = CertificateCategory.ADHKAR_STREAK,
            actionRouteKey = "prayers"
        ),
        RoyalMissionDefinition(
            id = "dhikr_shield",
            titleAr = "ثبات الأذكار الذهبي",
            titleEn = "Dhikr Steadfastness",
            subtitleAr = "أكمل 30 ذكراً من أذكار الصباح والمساء والسنن",
            subtitleEn = "Complete 30 morning, evening, or daily adhkar",
            rewardTitleAr = "شارة لقب «حافظ الأذكار» + شهادة مواظبة",
            rewardTitleEn = "Dhikr Guardian Badge + Certificate",
            founderNoteAr = "أحب الأعمال إلى الله أدومها وإن قلّ — دمت في حفظ الله وذكره.",
            founderNoteEn = "The most beloved deeds to Allah are the most consistent.",
            metricKey = MissionMetricKey.ADHKAR,
            targetValue = 30,
            giftType = RewardGiftType.BADGE,
            rarity = RewardRarity.ROYAL,
            unlockBadgeAr = "حافظ الأذكار",
            unlockBadgeEn = "Dhikr Guardian",
            certCategory = CertificateCategory.ADHKAR_STREAK,
            actionRouteKey = "adhkar"
        ),
        RoyalMissionDefinition(
            id = "quran_companion",
            titleAr = "رفيق المصحف الشريف",
            titleEn = "Quran Companion",
            subtitleAr = "اقرأ 50 آية داخل مصحف نور",
            subtitleEn = "Read 50 verses in the NOOR Mushaf",
            rewardTitleAr = "ثيم «الكسوة الذهبية» + شهادة تقدير ملكية",
            rewardTitleEn = "Kiswa Gold Theme + Royal Certificate",
            founderNoteAr = "اقرأ القرآن فإنه يأتي يوم القيامة شفيعاً لأصحابه.",
            founderNoteEn = "Read the Quran; it will intercede for its companions.",
            metricKey = MissionMetricKey.QURAN_VERSES,
            targetValue = 50,
            giftType = RewardGiftType.CERTIFICATE,
            rarity = RewardRarity.LEGENDARY,
            unlockThemeKey = RoyalVaultThemePreset.KISWA_GOLD.key,
            unlockBadgeAr = "رفيق المصحف",
            unlockBadgeEn = "Quran Companion",
            certCategory = CertificateCategory.QURAN_KHATM,
            actionRouteKey = "quran"
        ),
        RoyalMissionDefinition(
            id = "tasbih_serenity",
            titleAr = "درع التسبيح الهادئ",
            titleEn = "Serenity Tasbih",
            subtitleAr = "سبّح 300 تسبيحة بالمسبحة الذكية",
            subtitleEn = "Complete 300 tasbih counts",
            rewardTitleAr = "لقب «الذاكر المطمئن» + هالة ذهبية",
            rewardTitleEn = "Serene Remembrancer Badge + Halo",
            founderNoteAr = "ألا بذكر الله تطمئن القلوب — جعل الله لسانك رطباً بذكره.",
            founderNoteEn = "Verily in the remembrance of Allah do hearts find rest.",
            metricKey = MissionMetricKey.TASBIH,
            targetValue = 300,
            giftType = RewardGiftType.AMBIENT_GIFT,
            rarity = RewardRarity.ROYAL,
            unlockBadgeAr = "الذاكر المطمئن",
            unlockBadgeEn = "Serene Dhikr",
            certCategory = CertificateCategory.ADHKAR_STREAK,
            actionRouteKey = "tasbih"
        ),
        RoyalMissionDefinition(
            id = "streak_crown",
            titleAr = "تاج المواظبة (7 أيام)",
            titleEn = "7-Day Streak Crown",
            subtitleAr = "حافظ على سلسلة عبادتك 7 أيام متتالية",
            subtitleEn = "Maintain a 7-day worship streak",
            rewardTitleAr = "ثيم «رخام الحرم الليلي» + شارة مواظب نور",
            rewardTitleEn = "Haram Night Marble Theme + Crown Badge",
            founderNoteAr = "الثبات على الطاعة أعظم الكرامات — فخورون باستمرارك في نور.",
            founderNoteEn = "Steadfastness is the truest honor. Keep shining with NOOR.",
            metricKey = MissionMetricKey.STREAK_DAYS,
            targetValue = 7,
            giftType = RewardGiftType.THEME,
            rarity = RewardRarity.LEGENDARY,
            unlockThemeKey = RoyalVaultThemePreset.HARAM_MARBLE.key,
            unlockBadgeAr = "مواظب نور",
            unlockBadgeEn = "Steadfast Crown",
            certCategory = CertificateCategory.ADHKAR_STREAK,
            actionRouteKey = "stats"
        ),
        RoyalMissionDefinition(
            id = "sadaqah_impact",
            titleAr = "بصمة الصدقة والأثر الجاري",
            titleEn = "Ongoing Sadaqah Impact",
            subtitleAr = "سجّل 10 صلوات في يومياتك لتفتح بطاقة إهداء الأجر",
            subtitleEn = "Log 10 prayers to unlock the shareable Sadaqah Dedication Card",
            rewardTitleAr = "بطاقة «إهداء أجر ودعاء» باسم من تحب",
            rewardTitleEn = "Shareable Spiritual Dedication Card",
            founderNoteAr = "الدال على الخير كفاعله — شارك دعاءً وذكراً باسم من تحب صدقة جارية.",
            founderNoteEn = "Dedicate a noble prayer card for someone dear to you.",
            metricKey = MissionMetricKey.PRAYERS_LOGGED,
            targetValue = 10,
            giftType = RewardGiftType.SADAQAH_CARD,
            rarity = RewardRarity.SADAQAH,
            unlockBadgeAr = "صانع الأثر",
            unlockBadgeEn = "Impact Maker",
            certCategory = CertificateCategory.ADHKAR_STREAK,
            actionRouteKey = "prayers"
        )
    )

    fun ensureLoaded(context: Context) {
        synchronized(lock) {
            if (!loaded) {
                loadLocked(context.applicationContext)
                loaded = true
            }
        }
    }

    fun evaluateMissions(
        stats: StatsSummary,
        dawnOpensCount: Int,
        totalOpensCount: Int,
        vault: RoyalVaultState = _state.value
    ): List<MissionProgressSnapshot> {
        val list = buildList {
            if (vault.adminDrop.enabled) {
                val d = vault.adminDrop
                add(
                    RoyalMissionDefinition(
                        id = d.id,
                        titleAr = d.titleAr,
                        titleEn = d.titleEn,
                        subtitleAr = if (d.metricKey == MissionMetricKey.INSTANT) {
                            "هدية مفاجئة مُرسلة خصيصاً من إدارة تطبيق نور"
                        } else {
                            "حقق ${d.targetValue} في (${d.metricKey.labelAr}) لاستلام هدية الإدارة"
                        },
                        subtitleEn = if (d.metricKey == MissionMetricKey.INSTANT) {
                            "A special surprise gift dropped by NOOR Leadership"
                        } else {
                            "Reach ${d.targetValue} in (${d.metricKey.labelEn}) to unlock"
                        },
                        rewardTitleAr = d.rewardTitleAr,
                        rewardTitleEn = d.rewardTitleEn,
                        founderNoteAr = d.founderNoteAr,
                        founderNoteEn = d.founderNoteEn,
                        metricKey = d.metricKey,
                        targetValue = d.targetValue.coerceAtLeast(1),
                        giftType = RewardGiftType.ADMIN_SURPRISE,
                        rarity = RewardRarity.LEGENDARY,
                        unlockBadgeAr = d.badgeTitleAr,
                        unlockBadgeEn = d.badgeTitleEn,
                        isAdminDrop = true
                    )
                )
            }
            addAll(coreMissions)
        }

        return list.map { m ->
            val current = when (m.metricKey) {
                MissionMetricKey.DAWN_OPENS -> dawnOpensCount
                MissionMetricKey.ADHKAR -> stats.totalCompletedAdhkar
                MissionMetricKey.QURAN_VERSES -> stats.totalQuranVersesRead
                MissionMetricKey.TASBIH -> stats.allTimeTasbih
                MissionMetricKey.STREAK_DAYS -> stats.currentStreakDays
                MissionMetricKey.PRAYERS_LOGGED -> stats.totalPrayersLogged
                MissionMetricKey.TOTAL_OPENS -> totalOpensCount
                MissionMetricKey.INSTANT -> m.targetValue
            }
            val claim = vault.claims[m.id]
            MissionProgressSnapshot(
                mission = m,
                currentValue = current,
                isUnlocked = current >= m.targetValue,
                claimRecord = claim
            )
        }
    }

    fun countDawnOpensFromTracker(): Int {
        val hours = AppOpenChronicleTracker.snapshot.value.hourCounts
        return (3..5).sumOf { if (it < hours.size) hours[it] else 0 }
    }

    fun claimMissionReward(context: Context, mission: RoyalMissionDefinition): ClaimedRewardRecord {
        synchronized(lock) {
            ensureLoadedLocked(context.applicationContext)
            val current = _state.value
            current.claims[mission.id]?.let { return it }

            val record = ClaimedRewardRecord(
                missionId = mission.id,
                claimedAtMs = System.currentTimeMillis(),
                serialCode = generateGiftSerial(mission.id)
            )
            val updatedClaims = current.claims.toMutableMap().apply { put(mission.id, record) }
            // Anti-bloat invariant: keep all core missions + cap admin-drop history at MAX_STORED_CLAIMS
            if (updatedClaims.size > MAX_STORED_CLAIMS) {
                val coreIds = coreMissions.mapTo(mutableSetOf()) { it.id }
                val prunable = updatedClaims.values
                    .filter { it.missionId !in coreIds }
                    .sortedBy { it.claimedAtMs }
                val overflow = updatedClaims.size - MAX_STORED_CLAIMS
                prunable.take(overflow).forEach { updatedClaims.remove(it.missionId) }
            }
            val newTheme = if (mission.unlockThemeKey.isNotBlank() && current.equippedThemeKey == RoyalVaultThemePreset.EMERALD_CLASSIC.key) {
                mission.unlockThemeKey
            } else current.equippedThemeKey
            val newBadgeAr = if (current.equippedBadgeAr.isBlank() && mission.unlockBadgeAr.isNotBlank()) mission.unlockBadgeAr else current.equippedBadgeAr
            val newBadgeEn = if (current.equippedBadgeEn.isBlank() && mission.unlockBadgeEn.isNotBlank()) mission.unlockBadgeEn else current.equippedBadgeEn

            val updated = current.copy(
                claims = updatedClaims,
                equippedThemeKey = newTheme,
                equippedBadgeAr = newBadgeAr,
                equippedBadgeEn = newBadgeEn
            )
            _state.value = updated
            persistLocked(context.applicationContext, updated)
            return record
        }
    }

    fun equipTheme(context: Context, themeKey: String) {
        synchronized(lock) {
            ensureLoadedLocked(context.applicationContext)
            val updated = _state.value.copy(equippedThemeKey = themeKey)
            _state.value = updated
            persistLocked(context.applicationContext, updated)
        }
    }

    fun equipBadge(context: Context, badgeAr: String, badgeEn: String) {
        synchronized(lock) {
            ensureLoadedLocked(context.applicationContext)
            val updated = _state.value.copy(equippedBadgeAr = badgeAr, equippedBadgeEn = badgeEn)
            _state.value = updated
            persistLocked(context.applicationContext, updated)
        }
    }

    fun saveHonoreeName(context: Context, name: String) {
        synchronized(lock) {
            ensureLoadedLocked(context.applicationContext)
            val updated = _state.value.copy(sadaqahHonoreeName = name.trim().take(60))
            _state.value = updated
            persistLocked(context.applicationContext, updated)
        }
    }

    fun publishAdminGiftDrop(context: Context, config: AdminGiftDropConfig) {
        synchronized(lock) {
            ensureLoadedLocked(context.applicationContext)
            val normalized = config.copy(
                enabled = true,
                id = config.id.ifBlank { "drop_${System.currentTimeMillis() / 1000L}" },
                publishedAtMs = config.publishedAtMs.takeIf { it > 0L } ?: System.currentTimeMillis()
            )
            val updated = _state.value.copy(adminDrop = normalized)
            _state.value = updated
            persistLocked(context.applicationContext, updated)
        }
    }

    fun clearAdminGiftDrop(context: Context) {
        synchronized(lock) {
            ensureLoadedLocked(context.applicationContext)
            val updated = _state.value.copy(adminDrop = AdminGiftDropConfig(enabled = false))
            _state.value = updated
            persistLocked(context.applicationContext, updated)
        }
    }

    private fun sanitizeToken(raw: String, maxLen: Int): String =
        raw.replace("|", " ").replace("\n", " ").replace("\r", " ").trim().take(maxLen)

    fun encodeCloudDropPayload(config: AdminGiftDropConfig): String {
        val dropId = sanitizeToken(config.id.ifBlank { "cloud_${System.currentTimeMillis() / 1000L}" }, 48)
        return buildString {
            append(CLOUD_PAYLOAD_PREFIX)
            append(dropId).append('|')
            append(config.metricKey.name).append('|')
            append(config.targetValue.coerceIn(1, 9999)).append('|')
            append(sanitizeToken(config.badgeTitleAr, 32)).append('|')
            append(sanitizeToken(config.badgeTitleEn, 32)).append('|')
            append(sanitizeToken(config.rewardTitleAr, 80)).append('|')
            append(sanitizeToken(config.rewardTitleEn, 80)).append('|')
            append(sanitizeToken(config.founderNoteAr, 160)).append('|')
            append(sanitizeToken(config.founderNoteEn, 160))
        }.take(1950)
    }

    fun decodeCloudDropPayload(
        titleAr: String,
        titleEn: String,
        bodyEn: String,
        publishedAtMs: Long
    ): AdminGiftDropConfig? {
        if (!bodyEn.startsWith(CLOUD_PAYLOAD_PREFIX)) return null
        val parts = bodyEn.removePrefix(CLOUD_PAYLOAD_PREFIX).split("|")
        if (parts.size < 9) return null
        val dropId = parts[0].ifBlank { return null }
        val metric = MissionMetricKey.entries.firstOrNull { it.name == parts[1] } ?: MissionMetricKey.INSTANT
        val target = parts[2].toIntOrNull()?.coerceIn(1, 9999) ?: 1
        return AdminGiftDropConfig(
            enabled = true,
            id = dropId,
            titleAr = titleAr.ifBlank { "هدية خاصة من نور" },
            titleEn = titleEn.ifBlank { "Special NOOR Gift" },
            metricKey = metric,
            targetValue = target,
            badgeTitleAr = parts[3].ifBlank { "ضيف الشرف" },
            badgeTitleEn = parts[4].ifBlank { "Guest of Honor" },
            rewardTitleAr = parts[5].ifBlank { "وسام الشرف الملكي" },
            rewardTitleEn = parts[6].ifBlank { "Royal Honor Badge" },
            founderNoteAr = parts[7].ifBlank { "تقديراً لمداومتك على الخير." },
            founderNoteEn = parts[8].ifBlank { "In appreciation of your dedication." },
            publishedAtMs = publishedAtMs
        )
    }

    /**
     * Syncs the single cloud gift document (<1 KB) into the local vault without
     * ever blocking the main thread or creating extra Firestore listeners.
     */
    fun syncCloudDrop(
        context: Context,
        titleAr: String,
        titleEn: String,
        bodyEn: String,
        publishedAtMs: Long
    ) {
        val decoded = decodeCloudDropPayload(titleAr, titleEn, bodyEn, publishedAtMs) ?: return
        synchronized(lock) {
            ensureLoadedLocked(context.applicationContext)
            val current = _state.value.adminDrop
            // Skip disk write when nothing changed (zero unnecessary I/O)
            if (current.enabled && current.id == decoded.id && current.publishedAtMs == decoded.publishedAtMs) {
                return
            }
            val updated = _state.value.copy(adminDrop = decoded)
            _state.value = updated
            persistLocked(context.applicationContext, updated)
        }
    }

    fun generateGiftSerial(seed: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("NOOR_ROYAL_GIFT:$seed".toByteArray(Charsets.UTF_8))
        val hex = digest.take(3).joinToString("") { "%02X".format(it) }
        return "NOOR-GIFT-$hex"
    }

    private fun ensureLoadedLocked(appCtx: Context) {
        if (!loaded) {
            loadLocked(appCtx)
            loaded = true
        }
    }

    private fun loadLocked(appCtx: Context) {
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawClaims = prefs.getString(KEY_CLAIMS, "").orEmpty()
        val claimsMap = mutableMapOf<String, ClaimedRewardRecord>()
        rawClaims.split(";").forEach { entry ->
            val parts = entry.split("|")
            if (parts.size >= 3) {
                val id = parts[0]
                val ts = parts[1].toLongOrNull() ?: 0L
                val serial = parts[2]
                if (id.isNotBlank()) claimsMap[id] = ClaimedRewardRecord(id, ts, serial)
            }
        }
        val metricName = prefs.getString(KEY_DROP_METRIC, MissionMetricKey.INSTANT.name)
        val metric = MissionMetricKey.entries.firstOrNull { it.name == metricName } ?: MissionMetricKey.INSTANT
        val drop = AdminGiftDropConfig(
            enabled = prefs.getBoolean(KEY_DROP_ENABLED, false),
            id = prefs.getString(KEY_DROP_ID, "admin_drop_1").orEmpty().ifBlank { "admin_drop_1" },
            titleAr = prefs.getString(KEY_DROP_TITLE_AR, "هدية الفجر الخاصة").orEmpty(),
            titleEn = prefs.getString(KEY_DROP_TITLE_EN, "Special Dawn Gift").orEmpty(),
            rewardTitleAr = prefs.getString(KEY_DROP_REWARD_AR, "وسام ومباركة فريق نور").orEmpty(),
            rewardTitleEn = prefs.getString(KEY_DROP_REWARD_EN, "NOOR Team Honor Gift").orEmpty(),
            founderNoteAr = prefs.getString(KEY_DROP_NOTE_AR, "تقديراً لمداومتك على الخير والذكر في نور.").orEmpty(),
            founderNoteEn = prefs.getString(KEY_DROP_NOTE_EN, "In appreciation of your constancy in remembrance.").orEmpty(),
            metricKey = metric,
            targetValue = prefs.getInt(KEY_DROP_TARGET, 1).coerceAtLeast(1),
            badgeTitleAr = prefs.getString(KEY_DROP_BADGE_AR, "ضيف الشرف").orEmpty(),
            badgeTitleEn = prefs.getString(KEY_DROP_BADGE_EN, "Guest of Honor").orEmpty(),
            publishedAtMs = prefs.getLong(KEY_DROP_PUB_MS, 0L)
        )
        _state.value = RoyalVaultState(
            claims = claimsMap,
            equippedThemeKey = prefs.getString(KEY_THEME, RoyalVaultThemePreset.EMERALD_CLASSIC.key)
                ?: RoyalVaultThemePreset.EMERALD_CLASSIC.key,
            equippedBadgeAr = prefs.getString(KEY_BADGE_AR, "").orEmpty(),
            equippedBadgeEn = prefs.getString(KEY_BADGE_EN, "").orEmpty(),
            sadaqahHonoreeName = prefs.getString(KEY_HONOREE, "").orEmpty(),
            adminDrop = drop
        )
    }

    private fun persistLocked(appCtx: Context, state: RoyalVaultState) {
        val rawClaims = state.claims.values.joinToString(";") { "${it.missionId}|${it.claimedAtMs}|${it.serialCode}" }
        val d = state.adminDrop
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CLAIMS, rawClaims)
            .putString(KEY_THEME, state.equippedThemeKey)
            .putString(KEY_BADGE_AR, state.equippedBadgeAr)
            .putString(KEY_BADGE_EN, state.equippedBadgeEn)
            .putString(KEY_HONOREE, state.sadaqahHonoreeName)
            .putBoolean(KEY_DROP_ENABLED, d.enabled)
            .putString(KEY_DROP_ID, d.id)
            .putString(KEY_DROP_TITLE_AR, d.titleAr)
            .putString(KEY_DROP_TITLE_EN, d.titleEn)
            .putString(KEY_DROP_REWARD_AR, d.rewardTitleAr)
            .putString(KEY_DROP_REWARD_EN, d.rewardTitleEn)
            .putString(KEY_DROP_NOTE_AR, d.founderNoteAr)
            .putString(KEY_DROP_NOTE_EN, d.founderNoteEn)
            .putString(KEY_DROP_METRIC, d.metricKey.name)
            .putInt(KEY_DROP_TARGET, d.targetValue)
            .putString(KEY_DROP_BADGE_AR, d.badgeTitleAr)
            .putString(KEY_DROP_BADGE_EN, d.badgeTitleEn)
            .putLong(KEY_DROP_PUB_MS, d.publishedAtMs)
            .apply()
    }
}
