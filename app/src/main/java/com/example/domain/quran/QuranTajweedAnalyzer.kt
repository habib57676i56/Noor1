package com.example.domain.quran

import kotlin.math.roundToInt

/**
 * Authentic Quranic Tajweed Rule Categories analyzed directly from canonical Uthmani script
 * (with full Tashkeel, Maddah, Shaddah, Sukun, Tanween, and High Meem marks) + phonetic Makhraj comparison.
 */
enum class TajweedRuleType(
    val titleAr: String,
    val titleEn: String,
    val colorHex: Long
) {
    MADD(
        titleAr = "مدّ (٤–٦ حركات)",
        titleEn = "Madd (4–6 Beats)",
        colorHex = 0xFFE91E63L // Rose / Crimson
    ),
    GHUNNAH(
        titleAr = "غُنّة مشددة (حركتان)",
        titleEn = "Ghunnah (2 Beats)",
        colorHex = 0xFF9C27B0L // Royal Purple
    ),
    IDGHAM(
        titleAr = "إدغام",
        titleEn = "Idgham (Merging)",
        colorHex = 0xFF7E57C2L // Violet
    ),
    IKHFA(
        titleAr = "إخفاء حقيقي / شفوي",
        titleEn = "Ikhfa (Concealment)",
        colorHex = 0xFFF59E0BL // Warm Amber
    ),
    IQLAB(
        titleAr = "إقلاب",
        titleEn = "Iqlab (Conversion)",
        colorHex = 0xFF00ACC1L // Teal Cyan
    ),
    QALQALAH(
        titleAr = "قلقلة",
        titleEn = "Qalqalah (Echo)",
        colorHex = 0xFF0288D1L // Sapphire Blue
    ),
    MAKHRAJ_TAFKHEEM(
        titleAr = "مخرج حرف / تفخيم",
        titleEn = "Makhraj / Tafkheem",
        colorHex = 0xFFEF4444L // Alert Red
    )
}

/**
 * Single Tajweed rule occurrence or mistake/caution detected during Tasmia.
 */
data class TajweedFinding(
    val wordGlobalIndex: Int,
    val surahNumber: Int,
    val ayahNumber: Int,
    val wordUthmani: String,
    val ruleType: TajweedRuleType,
    val ruleDetailAr: String,
    val ruleDetailEn: String,
    val spokenWord: String? = null,
    val isMistakeOrCaution: Boolean = false
)

/**
 * Real-time & session-level voice clarity metrics derived from real Android SpeechRecognizer
 * microphone RMS energy + recognition confidence + recitation match precision.
 */
data class VoiceClaritySnapshot(
    val scorePercent: Int = 0,
    val labelAr: String = "بانتظار الصوت...",
    val labelEn: String = "Waiting for voice...",
    val tipAr: String = "اتلُ بصوت واضح ومعتدل قريباً من الميكروفون",
    val tipEn: String = "Recite clearly at a steady volume near the microphone",
    val isGood: Boolean = false
)

/**
 * Complete Tajweed + Voice Clarity Audit attached to every Smart Shatibiyyah Post-Stop Report.
 */
data class TajweedSessionAudit(
    val tajweedScorePercent: Int = 100,
    val voiceClarityPercent: Int = 0,
    val voiceClarityLabelAr: String = "غير مقاس",
    val voiceClarityLabelEn: String = "Not measured",
    val totalRulesInPassage: Int = 0,
    val ruleCounts: Map<TajweedRuleType, Int> = emptyMap(),
    val tajweedMistakesAndCautions: List<TajweedFinding> = emptyList(),
    val tajweedMasteredHighlights: List<TajweedFinding> = emptyList(),
    val summaryAr: String = "",
    val summaryEn: String = ""
)

object QuranTajweedAnalyzer {

    private const val SHADDAH = '\u0651'
    private const val SUKUN = '\u0652'
    private const val UTHMANI_SUKUN = '\u06E1'
    private const val MADDAH = '\u0653'
    private const val HIGH_MEEM_IQLAB = '\u06E2'
    private const val LOW_MEEM_IQLAB = '\u06ED'
    private val TANWEEN_CHARS = setOf('\u064B', '\u064C', '\u064D', '\u08F0', '\u08F1', '\u08F2')
    private val VOWEL_HARAKAT = setOf('\u064E', '\u064F', '\u0650', '\u064B', '\u064C', '\u064D', '\u0651')
    private val QALQALAH_LETTERS = setOf('ق', 'ط', 'ب', 'ج', 'د')
    private val IDGHAM_GHUNNAH_LETTERS = setOf('ي', 'ن', 'م', 'و')
    private val IDGHAM_NO_GHUNNAH_LETTERS = setOf('ل', 'ر')
    private val IKHFA_LETTERS = setOf('ص', 'ذ', 'ث', 'ك', 'ج', 'ش', 'ق', 'س', 'د', 'ط', 'ز', 'ف', 'ت', 'ض', 'ظ')
    private val HURUF_MUQATTAAT_MADD = setOf("الم", "المص", "الر", "المر", "كهيعص", "طسم", "طس", "يس", "ص", "حم", "عسق", "ق", "ن")

    /**
     * Evaluates live microphone signal & STT confidence into a real-time Voice Clarity score (0–100%).
     */
    fun evaluateLiveVoiceClarity(
        rmsNormalized: Float,
        recognitionConfidence: Float,
        isSpeakingActive: Boolean
    ): VoiceClaritySnapshot {
        if (!isSpeakingActive && rmsNormalized <= 0.02f && recognitionConfidence <= 0.01f) {
            return VoiceClaritySnapshot()
        }
        // Ideal RMS range is 0.22..0.85 (too quiet = muffled, clipped > 0.96 = slight distortion)
        val signalScore = when {
            rmsNormalized <= 0.04f -> 25f
            rmsNormalized < 0.18f -> 45f + (rmsNormalized / 0.18f) * 30f
            rmsNormalized <= 0.90f -> 82f + ((rmsNormalized - 0.18f) / 0.72f) * 18f
            else -> 88f
        }
        val confScore = if (recognitionConfidence > 0.01f) {
            (recognitionConfidence.coerceIn(0f, 1f) * 100f)
        } else {
            signalScore
        }
        val combined = ((signalScore * 0.55f) + (confScore * 0.45f)).roundToInt().coerceIn(15, 100)
        return snapshotFromScore(combined)
    }

    fun snapshotFromScore(scorePercent: Int): VoiceClaritySnapshot {
        val clamped = scorePercent.coerceIn(0, 100)
        return when {
            clamped == 0 -> VoiceClaritySnapshot()
            clamped >= 85 -> VoiceClaritySnapshot(
                scorePercent = clamped,
                labelAr = "صوت واضح جداً ($clamped%)",
                labelEn = "Crystal Clear Voice ($clamped%)",
                tipAr = "وضوح ممتاز ومخارج مسموعة بدقة عالية",
                tipEn = "Excellent vocal clarity and clean microphone pickup",
                isGood = true
            )
            clamped >= 68 -> VoiceClaritySnapshot(
                scorePercent = clamped,
                labelAr = "صوت واضح ($clamped%)",
                labelEn = "Clear Voice ($clamped%)",
                tipAr = "جودة جيدة — حافظ على نفس المسافة من الميكروفون",
                tipEn = "Good clarity — maintain steady distance from mic",
                isGood = true
            )
            else -> VoiceClaritySnapshot(
                scorePercent = clamped,
                labelAr = "الصوت منخفض أو مشوش ($clamped%)",
                labelEn = "Low / Noisy Voice ($clamped%)",
                tipAr = "اقترب قليلاً من الميكروفون ورتّل بصوت أوضح في مكان هادئ",
                tipEn = "Move slightly closer to the mic and recite in a quieter spot",
                isGood = false
            )
        }
    }

    /**
     * Detects the primary Tajweed rule on a single Uthmani word (used for live Tajweed color tags).
     */
    fun detectPrimaryRule(word: ExpectedPageWord, nextWord: ExpectedPageWord? = null): TajweedRuleType? {
        return detectWordRules(word, nextWord).firstOrNull()?.ruleType
    }

    /**
     * Detects all authentic Tajweed rules present in [word] (and its boundary with [nextWord]).
     */
    fun detectWordRules(
        word: ExpectedPageWord,
        nextWord: ExpectedPageWord? = null
    ): List<TajweedFinding> {
        val u = word.displayUthmani
        val out = mutableListOf<TajweedFinding>()

        // 1) Madd (Maddah mark ٓ or Huruf Muqatta'at)
        if (u.contains(MADDAH) || word.normalizedToken in HURUF_MUQATTAAT_MADD) {
            val isMuqattaat = word.normalizedToken in HURUF_MUQATTAAT_MADD
            out.add(
                TajweedFinding(
                    wordGlobalIndex = word.globalIndex,
                    surahNumber = word.surahNumber,
                    ayahNumber = word.ayahNumber,
                    wordUthmani = u,
                    ruleType = TajweedRuleType.MADD,
                    ruleDetailAr = if (isMuqattaat) {
                        "مد لازم حرفي (٦ حركات) في الحروف المقطّعة"
                    } else {
                        "مدّ واجب/جائز (٤–٦ حركات) — لا تقصر المدّ"
                    },
                    ruleDetailEn = if (isMuqattaat) {
                        "Required 6-beat Madd Harfi on Huruf Muqatta'at"
                    } else {
                        "Elongated Madd (4–6 beats) — sustain vowel cleanly"
                    }
                )
            )
        }

        // 2) Ghunnah Mushaddadah (نّ or مّ)
        if (hasMushaddadahGhunnah(u)) {
            out.add(
                TajweedFinding(
                    wordGlobalIndex = word.globalIndex,
                    surahNumber = word.surahNumber,
                    ayahNumber = word.ayahNumber,
                    wordUthmani = u,
                    ruleType = TajweedRuleType.GHUNNAH,
                    ruleDetailAr = "نون أو ميم مشددة — غُنّة أكمل ما تكون بمقدار حركتين",
                    ruleDetailEn = "Shaddah on Noon/Meem — hold nasal Ghunnah for 2 beats"
                )
            )
        }

        // 3) Iqlab (high/low small meem ۢ or نْ/tanween + ب)
        val nextFirstLetter = nextWord?.displayUthmani?.let { firstArabicLetter(it) }
        val endsWithNoonSakinahOrTanween = hasTrailingNoonSakinah(u) || hasTrailingTanween(u)
        val hasIntraIqlab = u.contains(HIGH_MEEM_IQLAB) || u.contains(LOW_MEEM_IQLAB) || hasIntraNoonBefore(u, setOf('ب'))
        if (hasIntraIqlab || (endsWithNoonSakinahOrTanween && nextFirstLetter == 'ب')) {
            out.add(
                TajweedFinding(
                    wordGlobalIndex = word.globalIndex,
                    surahNumber = word.surahNumber,
                    ayahNumber = word.ayahNumber,
                    wordUthmani = u,
                    ruleType = TajweedRuleType.IQLAB,
                    ruleDetailAr = "إقلاب النون الساكنة/التنوين ميماً مخفاة بغنة قبل الباء",
                    ruleDetailEn = "Iqlab — convert Noon/Tanween into soft Meem with Ghunnah before Baa"
                )
            )
        }

        // 4) Idgham (نْ/tanween + ي ن م و ل ر across word boundary)
        if (endsWithNoonSakinahOrTanween && nextFirstLetter != null &&
            (nextFirstLetter in IDGHAM_GHUNNAH_LETTERS || nextFirstLetter in IDGHAM_NO_GHUNNAH_LETTERS)
        ) {
            val withGhunnah = nextFirstLetter in IDGHAM_GHUNNAH_LETTERS
            val nextDisp = nextWord?.displayUthmani.orEmpty()
            out.add(
                TajweedFinding(
                    wordGlobalIndex = word.globalIndex,
                    surahNumber = word.surahNumber,
                    ayahNumber = word.ayahNumber,
                    wordUthmani = "$u $nextDisp".trim(),
                    ruleType = TajweedRuleType.IDGHAM,
                    ruleDetailAr = if (withGhunnah) {
                        "إدغام بغنة (حركتان) عند وصل «$u» بـ «$nextDisp»"
                    } else {
                        "إدغام كامل بغير غنة عند وصل «$u» بـ «$nextDisp»"
                    },
                    ruleDetailEn = if (withGhunnah) {
                        "Idgham with Ghunnah (2 beats) merging '$u' into '$nextDisp'"
                    } else {
                        "Idgham without Ghunnah merging '$u' into '$nextDisp'"
                    }
                )
            )
        }

        // 5) Ikhfa (intra-word or cross-word نْ/tanween + 15 Ikhfa letters, or مْ + ب)
        val hasIntraIkhfa = hasIntraNoonBefore(u, IKHFA_LETTERS)
        val hasCrossIkhfa = endsWithNoonSakinahOrTanween && nextFirstLetter != null && nextFirstLetter in IKHFA_LETTERS
        val hasLabialIkhfa = hasTrailingMeemSakinah(u) && nextFirstLetter == 'ب'
        if (hasIntraIkhfa || hasCrossIkhfa || hasLabialIkhfa) {
            out.add(
                TajweedFinding(
                    wordGlobalIndex = word.globalIndex,
                    surahNumber = word.surahNumber,
                    ayahNumber = word.ayahNumber,
                    wordUthmani = u,
                    ruleType = TajweedRuleType.IKHFA,
                    ruleDetailAr = if (hasLabialIkhfa) {
                        "إخفاء شفوي للميم الساكنة مع غنة حركتين قبل الباء"
                    } else {
                        "إخفاء حقيقي للنون الساكنة/التنوين مع غنة حركتين"
                    },
                    ruleDetailEn = if (hasLabialIkhfa) {
                        "Labial Ikhfa of Meem Sakinah with 2-beat Ghunnah before Baa"
                    } else {
                        "Ikhfa Haqiqi — conceal Noon/Tanween with 2-beat Ghunnah"
                    }
                )
            )
        }

        // 6) Qalqalah (sakin ق ط ب ج د inside word or at Ayah Waqf end)
        if (hasQalqalah(u, isEndOfAyah = word.isLastWordOfAyah)) {
            out.add(
                TajweedFinding(
                    wordGlobalIndex = word.globalIndex,
                    surahNumber = word.surahNumber,
                    ayahNumber = word.ayahNumber,
                    wordUthmani = u,
                    ruleType = TajweedRuleType.QALQALAH,
                    ruleDetailAr = if (word.isLastWordOfAyah) {
                        "قلقلة كبرى عند الوقف على أحد حروف (قطب جد)"
                    } else {
                        "قلقلة صغرى على الحرف الساكن من حروف (قطب جد)"
                    },
                    ruleDetailEn = if (word.isLastWordOfAyah) {
                        "Major Qalqalah bounce when pausing on (ق ط ب ج د)"
                    } else {
                        "Minor Qalqalah bounce on sakin (ق ط ب ج د)"
                    }
                )
            )
        }

        return out
    }

    /**
     * Checks whether a spoken Arabic word reveals a specific Makhraj / Tafkheem letter substitution
     * against the expected canonical word (e.g. س instead of ص, ظ instead of ض, ز instead of ذ, ت instead of ط).
     */
    fun detectMakhrajTafkheemMismatch(
        word: ExpectedPageWord,
        rawSpokenWord: String?
    ): TajweedFinding? {
        if (rawSpokenWord.isNullOrBlank()) return null
        val spokenClean = stripHarakaKeepLetters(rawSpokenWord)
        val expectedClean = stripHarakaKeepLetters(word.displayUthmani)
        if (spokenClean.isBlank() || expectedClean.isBlank() || spokenClean == expectedClean) return null

        val checks = listOf(
            Triple('ص', 'س', "تفخيم الصاد (قيلت سيناً «س» — فخّم الصاد وأطبق اللسان)" to "Tafkheem of Sad (heard Seen — thicken Sad)"),
            Triple('ض', 'ظ', "مخرج الضاد (قيلت ظاءً «ظ» — أخرج الضاد من حافة اللسان)" to "Makhraj of Dad (heard Za — articulate Dad from tongue edge)"),
            Triple('ض', 'د', "تفخيم ومخرج الضاد (قيلت دالاً «د»)" to "Makhraj of Dad (heard Dal)"),
            Triple('ط', 'ت', "تفخيم الطاء (قيلت تاءً «ت» — فخّم الطاء باستعلاء وإطباق)" to "Tafkheem of Ta (heard light Ta — pronounce heavy Ta)"),
            Triple('ذ', 'ز', "مخرج الذال (قيلت زاياً «ز» — أخرج طرف اللسان في الذال)" to "Makhraj of Dhal (heard Zay — place tongue tip gently)"),
            Triple('ذ', 'د', "مخرج الذال (قيلت دالاً «د» — أخرج طرف اللسان في الذال)" to "Makhraj of Dhal (heard Dal)"),
            Triple('ث', 'س', "مخرج الثاء (قيلت سيناً «س» — أخرج طرف اللسان في الثاء)" to "Makhraj of Tha (heard Seen — place tongue tip gently)"),
            Triple('ق', 'ك', "تفخيم ومخرج القاف (قيلت كافاً «ك» — أخرج القاف من أقصى اللسان)" to "Makhraj of Qaf (heard Kaf — articulate deep Qaf)"),
            Triple('ح', 'ه', "مخرج الحاء (قيلت هاءً «ه» — صفِّ الحاء من وسط الحلق)" to "Makhraj of Ha (heard soft Ha — clear mid-throat Ha)"),
            Triple('ع', 'ا', "مخرج العين (تحتاج إبرازاً أوضح من وسط الحلق)" to "Makhraj of Ayn (articulate clearly from mid-throat)")
        )

        for ((expChar, spkChar, msgs) in checks) {
            if (expectedClean.contains(expChar) && !spokenClean.contains(expChar) && spokenClean.contains(spkChar)) {
                return TajweedFinding(
                    wordGlobalIndex = word.globalIndex,
                    surahNumber = word.surahNumber,
                    ayahNumber = word.ayahNumber,
                    wordUthmani = word.displayUthmani,
                    ruleType = TajweedRuleType.MAKHRAJ_TAFKHEEM,
                    ruleDetailAr = msgs.first,
                    ruleDetailEn = msgs.second,
                    spokenWord = rawSpokenWord,
                    isMistakeOrCaution = true
                )
            }
        }
        return null
    }

    /**
     * Generates the full Post-Stop Tajweed & Voice Clarity Audit over all recited words.
     */
    fun auditSession(
        wordReviews: List<ProgressiveWordReview>,
        matchedSpokenByWordIndex: Map<Int, String>,
        avgVoiceClarityPercent: Int
    ): TajweedSessionAudit {
        val recitedReviews = wordReviews.filter { it.status != WordTasmiaStatus.HIDDEN }
        if (recitedReviews.isEmpty()) {
            val vc = snapshotFromScore(avgVoiceClarityPercent)
            return TajweedSessionAudit(
                tajweedScorePercent = 0,
                voiceClarityPercent = vc.scorePercent,
                voiceClarityLabelAr = vc.labelAr,
                voiceClarityLabelEn = vc.labelEn,
                summaryAr = "لم يتم تقييم أحكام التجويد بعد — ابدأ التسميع لتفعيل المحلل التجويدي.",
                summaryEn = "Start reciting to activate the live Tajweed & Voice Clarity analyzer."
            )
        }

        val ruleCounts = LinkedHashMap<TajweedRuleType, Int>()
        val mistakesAndCautions = mutableListOf<TajweedFinding>()
        val masteredHighlights = mutableListOf<TajweedFinding>()

        for (i in recitedReviews.indices) {
            val review = recitedReviews[i]
            val nextWord = recitedReviews.getOrNull(i + 1)?.word
            val rules = detectWordRules(review.word, nextWord)
            val spokenForWord = review.spokenWord ?: matchedSpokenByWordIndex[review.word.globalIndex]

            // 1) Check phonetic Makhraj / Tafkheem substitution (even on phonetically accepted words!)
            val makhrajIssue = detectMakhrajTafkheemMismatch(review.word, spokenForWord)
            if (makhrajIssue != null) {
                ruleCounts[TajweedRuleType.MAKHRAJ_TAFKHEEM] =
                    (ruleCounts[TajweedRuleType.MAKHRAJ_TAFKHEEM] ?: 0) + 1
                mistakesAndCautions.add(makhrajIssue)
            }

            // 2) Audit every canonical Tajweed rule present on this word
            val wordHadRecitationError = review.status == WordTasmiaStatus.MISTAKE_SUBSTITUTED ||
                review.status == WordTasmiaStatus.SKIPPED_OMITTED

            for (r in rules) {
                ruleCounts[r.ruleType] = (ruleCounts[r.ruleType] ?: 0) + 1
                if (wordHadRecitationError) {
                    mistakesAndCautions.add(
                        r.copy(
                            spokenWord = spokenForWord,
                            isMistakeOrCaution = true
                        )
                    )
                } else if (masteredHighlights.size < 16) {
                    masteredHighlights.add(r.copy(isMistakeOrCaution = false))
                }
            }
        }

        val totalRules = ruleCounts.values.sum()
        val errorCount = mistakesAndCautions.size
        val tajweedScore = when {
            totalRules == 0 && errorCount == 0 -> 100
            else -> {
                val denom = maxOf(totalRules, recitedReviews.size / 2, 1)
                val penalty = (errorCount.toFloat() / denom.toFloat()).coerceIn(0f, 1f)
                ((1f - penalty * 0.85f) * 100f).roundToInt().coerceIn(25, 100)
            }
        }

        val vc = snapshotFromScore(avgVoiceClarityPercent)
        val summaryAr = buildString {
            append("تم تحليل $totalRules حكماً تجويدياً في المقطع المتلو بدقة $tajweedScore%.")
            if (mistakesAndCautions.isEmpty()) {
                append(" ما شاء الله، لم تُرصد أخطاء مخارج أو تجويد في الكلمات المتلوة!")
            } else {
                append(" تم رصد ${mistakesAndCautions.size} موضع تنبيه/خطأ تجويدي لمراجعته.")
            }
            if (vc.scorePercent > 0) {
                append(" وضوح الصوت: ${vc.labelAr}.")
            }
        }
        val summaryEn = buildString {
            append("Analyzed $totalRules Tajweed rules across the recited passage ($tajweedScore% mastery).")
            if (mistakesAndCautions.isEmpty()) {
                append(" MashAllah, no Makhraj or Tajweed cautions detected!")
            } else {
                append(" Found ${mistakesAndCautions.size} Tajweed/Makhraj items to review.")
            }
            if (vc.scorePercent > 0) {
                append(" Voice clarity: ${vc.labelEn}.")
            }
        }

        return TajweedSessionAudit(
            tajweedScorePercent = tajweedScore,
            voiceClarityPercent = vc.scorePercent,
            voiceClarityLabelAr = vc.labelAr,
            voiceClarityLabelEn = vc.labelEn,
            totalRulesInPassage = totalRules,
            ruleCounts = ruleCounts,
            tajweedMistakesAndCautions = mistakesAndCautions,
            tajweedMasteredHighlights = masteredHighlights,
            summaryAr = summaryAr,
            summaryEn = summaryEn
        )
    }

    private fun hasMushaddadahGhunnah(word: String): Boolean {
        for (i in 0 until word.length - 1) {
            val ch = word[i]
            if (ch == 'ن' || ch == 'م') {
                // Shaddah may appear immediately or after a single diacritic
                if (word[i + 1] == SHADDAH || (i + 2 < word.length && word[i + 2] == SHADDAH && !isArabicLetter(word[i + 1]))) {
                    return true
                }
            }
        }
        return false
    }

    private fun hasTrailingTanween(word: String): Boolean {
        val letters = word.filterNot { it in setOf(' ', '\u06D6', '\u06D7', '\u06D8', '\u06D9', '\u06DA', '\u06DB', '\u06DC') }
        val tail = letters.takeLast(4)
        return tail.any { it in TANWEEN_CHARS }
    }

    private fun hasTrailingNoonSakinah(word: String): Boolean {
        val cleaned = word.trimEnd { !isArabicLetter(it) && it != SUKUN && it != UTHMANI_SUKUN && it !in VOWEL_HARAKAT }
        val lastLetterIdx = cleaned.indexOfLast { isArabicLetter(it) }
        if (lastLetterIdx < 0 || cleaned[lastLetterIdx] != 'ن') return false
        val trailingMarks = cleaned.substring(lastLetterIdx + 1)
        // In Uthmani script, Noon Sakinah before Idgham/Ikhfa is often written bare (no vowel harakah) or with sukun
        val hasVowel = trailingMarks.any { it in VOWEL_HARAKAT }
        return !hasVowel || trailingMarks.contains(SUKUN) || trailingMarks.contains(UTHMANI_SUKUN)
    }

    private fun hasTrailingMeemSakinah(word: String): Boolean {
        val cleaned = word.trimEnd { !isArabicLetter(it) && it != SUKUN && it != UTHMANI_SUKUN && it !in VOWEL_HARAKAT }
        val lastLetterIdx = cleaned.indexOfLast { isArabicLetter(it) }
        if (lastLetterIdx < 0 || cleaned[lastLetterIdx] != 'م') return false
        val trailingMarks = cleaned.substring(lastLetterIdx + 1)
        val hasVowel = trailingMarks.any { it in VOWEL_HARAKAT }
        return !hasVowel || trailingMarks.contains(SUKUN) || trailingMarks.contains(UTHMANI_SUKUN)
    }

    private fun hasIntraNoonBefore(word: String, targetNextLetters: Set<Char>): Boolean {
        for (i in word.indices) {
            if (word[i] != 'ن') continue
            // Collect diacritics attached to this ن
            var j = i + 1
            var hasVowelOrShaddah = false
            while (j < word.length && !isArabicLetter(word[j])) {
                if (word[j] in VOWEL_HARAKAT) hasVowelOrShaddah = true
                j++
            }
            if (!hasVowelOrShaddah && j < word.length && word[j] in targetNextLetters) {
                return true
            }
        }
        return false
    }

    private fun hasQalqalah(word: String, isEndOfAyah: Boolean): Boolean {
        for (i in word.indices) {
            val ch = word[i]
            if (ch !in QALQALAH_LETTERS) continue
            var j = i + 1
            var hasSukun = false
            while (j < word.length && !isArabicLetter(word[j])) {
                if (word[j] == SUKUN || word[j] == UTHMANI_SUKUN) hasSukun = true
                j++
            }
            if (hasSukun) return true
        }
        if (isEndOfAyah) {
            val lastLetter = word.lastOrNull { isArabicLetter(it) }
            if (lastLetter != null && lastLetter in QALQALAH_LETTERS) return true
        }
        return false
    }

    private fun firstArabicLetter(word: String): Char? =
        word.firstOrNull { isArabicLetter(it) }

    private fun isArabicLetter(ch: Char): Boolean = ch in '\u0621'..'\u064A'

    private fun stripHarakaKeepLetters(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            when {
                ch == 'أ' || ch == 'إ' || ch == 'آ' || ch == 'ٱ' -> sb.append('ا')
                ch == 'ى' || ch == 'ئ' -> sb.append('ي')
                ch == 'ة' -> sb.append('ه')
                ch == 'ؤ' -> sb.append('و')
                isArabicLetter(ch) -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}
