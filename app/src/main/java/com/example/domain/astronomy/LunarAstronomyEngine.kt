package com.example.domain.astronomy

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt

data class LunarPhaseSnapshot(
    val ageDays: Double,
    val synodicPeriodDays: Double,
    val phaseFraction: Double, // 0.0 = New Moon, 0.5 = Full Moon, 1.0 = New Moon
    val illuminationPercent: Double,
    val isWaxing: Boolean,
    val phaseNameAr: String,
    val phaseNameEn: String,
    val phaseNameUz: String,
    val lunarMansionAr: String,
    val lunarMansionEn: String,
    val daysToNextNewMoon: Double,
    val daysToNextFullMoon: Double
)

enum class EclipseKind {
    NONE,
    PENUMBRAL_LUNAR,
    PARTIAL_LUNAR,
    TOTAL_LUNAR,
    PARTIAL_SOLAR,
    ANNULAR_SOLAR,
    TOTAL_SOLAR
}

data class LiveEclipseState(
    val kind: EclipseKind = EclipseKind.NONE,
    val magnitude: Float = 0f,     // 0.0 (none) .. 1.0 (peak totality / maximum eclipse)
    val progress: Float = 0.5f     // 0.0 (ingress) .. 0.5 (mid-eclipse) .. 1.0 (egress)
) {
    val isLunar: Boolean get() = kind == EclipseKind.PENUMBRAL_LUNAR || kind == EclipseKind.PARTIAL_LUNAR || kind == EclipseKind.TOTAL_LUNAR
    val isSolar: Boolean get() = kind == EclipseKind.PARTIAL_SOLAR || kind == EclipseKind.ANNULAR_SOLAR || kind == EclipseKind.TOTAL_SOLAR
    val isActive: Boolean get() = kind != EclipseKind.NONE && magnitude > 0.01f
    val isAnnularSolar: Boolean get() = kind == EclipseKind.ANNULAR_SOLAR
}

/**
 * Pure Kotlin Astronomical Crescent & Lunar Phase Engine.
 * Calculates Moon Age, Illumination %, Waxing/Waning state, and the 28 Classical Arabic Lunar Mansions
 * (المنازل القمرية الـ٢٨) from any UTC epoch timestamp.
 */
object LunarAstronomyEngine {

    const val SYNODIC_MONTH_DAYS = 29.53058867

    // Reference New Moon: 2000-01-06 18:14 UTC (JD 2451550.259722 -> Unix epoch 947182440000L)
    private const val REFERENCE_NEW_MOON_MS = 947_182_440_000L
    private const val MS_PER_DAY = 86_400_000.0

    private val arabicMansions: List<Pair<String, String>> = listOf(
        "الشرطان" to "Al-Sharatan",
        "البطين" to "Al-Butain",
        "الثريا" to "Al-Thurayya",
        "الدبران" to "Al-Dabaran",
        "الهقعة" to "Al-Haq'ah",
        "الهنعة" to "Al-Han'ah",
        "الذراع" to "Al-Dhira'",
        "النثرة" to "Al-Nathrah",
        "الطرف" to "Al-Tarf",
        "الجبهة" to "Al-Jabhah",
        "الزبرة" to "Al-Zubrah",
        "الصرفة" to "Al-Sarfah",
        "العواء" to "Al-'Awwa",
        "السماك" to "Al-Simak",
        "الغفر" to "Al-Ghafr",
        "الزبانى" to "Al-Zubana",
        "الإكليل" to "Al-Iklil",
        "القلب" to "Al-Qalb",
        "الشولة" to "Al-Shawlah",
        "النعائم" to "Al-Na'a'im",
        "البلدة" to "Al-Baldah",
        "سعد الذابح" to "Sa'd al-Dhabih",
        "سعد بلع" to "Sa'd Bula'",
        "سعد السعود" to "Sa'd al-Su'ud",
        "سعد الأخبية" to "Sa'd al-Akhbiyah",
        "الفرغ المقدم" to "Al-Fargh al-Muqaddam",
        "الفرغ المؤخر" to "Al-Fargh al-Mu'akhkhar",
        "بطن الحوت" to "Batn al-Hut"
    )

    fun computeLunarPhase(epochMillis: Long): LunarPhaseSnapshot {
        val daysSinceRef = (epochMillis - REFERENCE_NEW_MOON_MS) / MS_PER_DAY
        val cycles = daysSinceRef / SYNODIC_MONTH_DAYS
        val frac = (cycles - floor(cycles)).coerceIn(0.0, 1.0)
        val age = frac * SYNODIC_MONTH_DAYS
        val illumination = ((1.0 - cos(2.0 * PI * frac)) / 2.0) * 100.0
        val waxing = frac < 0.5

        val (ar, en, uz) = when {
            age < 1.2 || age >= 28.3 -> Triple("محاق (ولادة الهلال)", "New Moon", "Yangi oy (Mahoq)")
            age < 6.4 -> Triple("هلال متزايد", "Waxing Crescent", "O'sayotgan hilol")
            age < 8.4 -> Triple("تربيع أول", "First Quarter", "Birinchi chorak")
            age < 13.8 -> Triple("أحدب متزايد", "Waxing Gibbous", "To'lishayotgan oy")
            age < 15.8 -> Triple("بدر مكتمل", "Full Moon", "To'lin oy (Badr)")
            age < 21.1 -> Triple("أحدب متناقص", "Waning Gibbous", "Kamayayotgan qavariq oy")
            age < 23.1 -> Triple("تربيع أخير", "Last Quarter", "Oxirgi chorak")
            age >= 26.0 -> Triple("هلال العرجون القديم", "Old Crescent (Urjun)", "Eski ingichka hilol")
            else -> Triple("هلال متناقص", "Waning Crescent", "Kamayayotgan hilol")
        }

        val mansionIndex = ((frac * 28.0).toInt()).coerceIn(0, 27)
        val (mAr, mEn) = arabicMansions[mansionIndex]

        val toNewMoon = SYNODIC_MONTH_DAYS - age
        val fullAge = SYNODIC_MONTH_DAYS / 2.0
        val toFullMoon = if (age <= fullAge) fullAge - age else (SYNODIC_MONTH_DAYS - age) + fullAge

        return LunarPhaseSnapshot(
            ageDays = age,
            synodicPeriodDays = SYNODIC_MONTH_DAYS,
            phaseFraction = frac,
            illuminationPercent = (illumination * 10.0).roundToInt() / 10.0,
            isWaxing = waxing,
            phaseNameAr = ar,
            phaseNameEn = en,
            phaseNameUz = uz,
            lunarMansionAr = mAr,
            lunarMansionEn = mEn,
            daysToNextNewMoon = toNewMoon,
            daysToNextFullMoon = toFullMoon
        )
    }

    /**
     * Evaluates tonight's Islamic Hilal sighting conditions combining lunar age & live cloud cover %.
     */
    fun sightingVerdictAr(ageDays: Double, cloudCoverPercent: Int): String = when {
        cloudCoverPercent > 75 -> "سماء غائمة (${cloudCoverPercent}%) — قد تصعب الرؤية البصرية للهلال الليلة"
        ageDays in 0.8..3.5 && cloudCoverPercent <= 35 -> "ظروف مثالية لرؤية الهلال الجديد بالعين المجردة بعد المغرب (غيوم ${cloudCoverPercent}%)"
        ageDays < 0.8 -> "القمر في طور المحاق — لم يتكوّن الهلال القابل للرؤية بعد"
        ageDays in 13.5..16.0 -> "ليلة بدر مضيء (أيام البيض) — نسبة السطوع عالية والسماء صافية بنسبة ${100 - cloudCoverPercent}%"
        else -> "صفاء السماء الليلة ${100 - cloudCoverPercent}% — القمر واضح في طوره الحالي"
    }

    fun sightingVerdictEn(ageDays: Double, cloudCoverPercent: Int): String = when {
        cloudCoverPercent > 75 -> "Heavy cloud cover (${cloudCoverPercent}%) — visual crescent sighting is difficult tonight."
        ageDays in 0.8..3.5 && cloudCoverPercent <= 35 -> "Prime crescent sighting window after Maghrib! Clear skies (${100 - cloudCoverPercent}%)."
        ageDays < 0.8 -> "Moon is currently in New Moon phase — crescent not yet visible."
        ageDays in 13.5..16.0 -> "Full Moon night (Ayyam al-Bid) — bright skies with ${100 - cloudCoverPercent}% clarity."
        else -> "Sky clarity is ${100 - cloudCoverPercent}% tonight — Moon clearly observable."
    }

    fun sightingVerdictUz(ageDays: Double, cloudCoverPercent: Int): String = when {
        cloudCoverPercent > 75 -> "Osmon bulutli (${cloudCoverPercent}%) — hilolni ko'rish qiyin bo'lishi mumkin."
        ageDays in 0.8..3.5 && cloudCoverPercent <= 35 -> "Shomdan keyin yangi hilolni ko'rish uchun a'lo sharoit (osmon ${100 - cloudCoverPercent}% ochiq)!"
        ageDays < 0.8 -> "Hozir yangi oy (Mahoq) — hilol hali ko'rinmaydi."
        ageDays in 13.5..16.0 -> "To'lin oy (Ayyomul-biyz) kechasi — osmon ${100 - cloudCoverPercent}% tiniq."
        else -> "Bugun kechasi osmon tiniqligi ${100 - cloudCoverPercent}%."
    }

    private data class VerifiedEclipsePeak(
        val year: Int,
        val month: Int,
        val day: Int,
        val hourUtc: Int,
        val minuteUtc: Int,
        val halfDurationMinutes: Double,
        val kind: EclipseKind,
        val maxMagnitude: Float
    )

    // Verified NASA Five Millennium Canon UTC mid-eclipse peaks (2026–2029)
    private val verifiedEclipses: List<VerifiedEclipsePeak> = listOf(
        VerifiedEclipsePeak(2026, 3, 3, 11, 33, 169.0, EclipseKind.TOTAL_LUNAR, 1.0f),
        VerifiedEclipsePeak(2026, 8, 12, 17, 46, 128.0, EclipseKind.TOTAL_SOLAR, 1.0f),
        VerifiedEclipsePeak(2026, 8, 28, 4, 13, 166.0, EclipseKind.PARTIAL_LUNAR, 0.93f),
        VerifiedEclipsePeak(2027, 2, 6, 16, 0, 125.0, EclipseKind.ANNULAR_SOLAR, 0.93f),
        VerifiedEclipsePeak(2027, 2, 20, 23, 12, 120.0, EclipseKind.PENUMBRAL_LUNAR, 0.35f),
        VerifiedEclipsePeak(2027, 7, 18, 16, 3, 115.0, EclipseKind.PENUMBRAL_LUNAR, 0.28f),
        VerifiedEclipsePeak(2027, 8, 2, 10, 7, 132.0, EclipseKind.TOTAL_SOLAR, 1.0f),
        VerifiedEclipsePeak(2027, 8, 17, 7, 13, 110.0, EclipseKind.PENUMBRAL_LUNAR, 0.25f),
        VerifiedEclipsePeak(2028, 1, 12, 4, 13, 128.0, EclipseKind.PARTIAL_LUNAR, 0.45f),
        VerifiedEclipsePeak(2028, 1, 26, 15, 8, 124.0, EclipseKind.ANNULAR_SOLAR, 0.92f),
        VerifiedEclipsePeak(2028, 7, 6, 18, 19, 132.0, EclipseKind.PARTIAL_LUNAR, 0.39f),
        VerifiedEclipsePeak(2028, 7, 22, 2, 56, 125.0, EclipseKind.TOTAL_SOLAR, 1.0f),
        VerifiedEclipsePeak(2028, 12, 31, 16, 52, 162.0, EclipseKind.TOTAL_LUNAR, 1.0f),
        VerifiedEclipsePeak(2029, 6, 26, 3, 22, 168.0, EclipseKind.TOTAL_LUNAR, 1.0f),
        VerifiedEclipsePeak(2029, 12, 20, 22, 42, 165.0, EclipseKind.TOTAL_LUNAR, 1.0f)
    )

    /**
     * Evaluates whether a real astronomical Solar or Lunar eclipse is actively in progress
     * at the provided UTC epoch timestamp. Returns [EclipseKind.NONE] outside real eclipse windows.
     */
    fun computeLiveEclipse(epochMillis: Long): LiveEclipseState {
        val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
        for (ev in verifiedEclipses) {
            cal.set(ev.year, ev.month - 1, ev.day, ev.hourUtc, ev.minuteUtc, 0)
            cal.set(java.util.Calendar.MILLISECOND, 0)
            val dtMinutes = (epochMillis - cal.timeInMillis) / 60_000.0
            if (kotlin.math.abs(dtMinutes) <= ev.halfDurationMinutes) {
                val norm = (dtMinutes / ev.halfDurationMinutes).toFloat().coerceIn(-1f, 1f)
                val progress = ((norm + 1f) * 0.5f).coerceIn(0f, 1f)
                // Smooth realistic cosine ingress -> totality plateau -> egress curve
                val magRaw = cos(norm * (PI * 0.5)).toFloat().coerceIn(0f, 1f)
                val easedMag = if (ev.kind == EclipseKind.TOTAL_LUNAR || ev.kind == EclipseKind.TOTAL_SOLAR) {
                    (magRaw * 1.18f).coerceIn(0f, 1f)
                } else {
                    magRaw
                }
                return LiveEclipseState(
                    kind = ev.kind,
                    magnitude = (easedMag * ev.maxMagnitude).coerceIn(0f, 1f),
                    progress = progress
                )
            }
        }
        return LiveEclipseState()
    }
}
