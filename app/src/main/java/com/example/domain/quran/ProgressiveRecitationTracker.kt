package com.example.domain.quran

import com.example.domain.model.QuranVerse

/**
 * Single immutable Uthmani Quranic word belonging to the active Mushaf page or Surah scope.
 * Never mutates or rewrites canonical Quranic text.
 */
data class ExpectedPageWord(
    val globalIndex: Int,
    val surahNumber: Int,
    val ayahNumber: Int,
    val wordIndexInAyah: Int,
    val displayUthmani: String,
    val normalizedToken: String,
    val isLastWordOfAyah: Boolean,
    val isFirstWordOfSurah: Boolean
)

/**
 * Reactive snapshot for the "Write-As-I-Recite" (يكتب وراي) progressive Quran memorization UI.
 */
data class ProgressiveRecitationState(
    val scopeTitleAr: String = "سورة الفاتحة",
    val scopeTitleEn: String = "Al-Fatihah",
    val words: List<ExpectedPageWord> = emptyList(),
    val verses: List<QuranVerse> = emptyList(),
    val revealedCount: Int = 0,
    val totalWords: Int = 0,
    val currentSurahNumber: Int = 1,
    val currentAyahNumber: Int = 1,
    val mistakeCount: Int = 0,
    val mistakeEventId: Int = 0,
    val isMistakeActive: Boolean = false,
    val lastMistakeSpoken: String = "",
    val lastMistakeAyah: Int = 1,
    val lastMatchedWord: String = ""
) {
    val isCompleted: Boolean
        get() = totalWords > 0 && revealedCount >= totalWords

    val progressFraction: Float
        get() = if (totalWords <= 0) 0f else (revealedCount.toFloat() / totalWords.toFloat()).coerceIn(0f, 1f)

    val hiddenRemainingCount: Int
        get() = (totalWords - revealedCount).coerceAtLeast(0)

    val currentExpectedWord: ExpectedPageWord?
        get() = words.getOrNull(revealedCount)
}

/**
 * Pure-Kotlin word-by-word progressive Quran dictation tracker across ALL 114 Surahs and
 * ALL 604 Madinah Mushaf pages.
 *
 * Behavior guarantees:
 * 1. All words in the loaded Mushaf page / Surah start hidden (`revealedCount = 0`).
 * 2. Each correctly recited Arabic word reveals and advances the cursor by 1 Uthmani word
 *    ("أنا أقول وهو يكتب من ورائي").
 * 3. When a spoken word does NOT match the next expected word at `words[revealedCount]`:
 *    - `revealedCount` NEVER advances (does NOT reveal/write the hidden word).
 *    - `mistakeEventId` & `mistakeCount` increment so the UI flashes feedback and plays the
 *      audible mistake alert sound ("عندما أخطأ فيه لا يكتب يطلع صوت").
 * 4. Handles live partial STT prefixes gracefully without false-positive beeps mid-word, while
 *    strictly enforcing word accuracy on completed tokens and final transcripts.
 */
class ProgressiveRecitationTracker {

    private var currentTitleAr: String = "سورة الفاتحة"
    private var currentTitleEn: String = "Al-Fatihah"
    private var loadedVerses: List<QuranVerse> = emptyList()
    private var expectedWords: List<ExpectedPageWord> = emptyList()
    private var revealedCount: Int = 0
    private var mistakeCount: Int = 0
    private var mistakeEventId: Int = 0
    private var isMistakeActive: Boolean = false
    private var lastMistakeSpoken: String = ""
    private var lastMistakeAyah: Int = 1
    private var lastMatchedWord: String = ""

    private var lastTokens: List<String> = emptyList()
    private var consumedTokenCount: Int = 0
    private var tokenMatchedExpectedIdx: MutableList<Int> = mutableListOf()
    private var lockedCommittedTokens: List<String> = emptyList()
    private var lastFinalizedSegmentTokens: List<String> = emptyList()

    fun getState(): ProgressiveRecitationState {
        val currentTarget = expectedWords.getOrNull(revealedCount) ?: expectedWords.lastOrNull()
        return ProgressiveRecitationState(
            scopeTitleAr = currentTitleAr,
            scopeTitleEn = currentTitleEn,
            words = expectedWords,
            verses = loadedVerses,
            revealedCount = revealedCount,
            totalWords = expectedWords.size,
            currentSurahNumber = currentTarget?.surahNumber ?: loadedVerses.firstOrNull()?.surahNumber ?: 1,
            currentAyahNumber = currentTarget?.ayahNumber ?: loadedVerses.firstOrNull()?.numberInSurah ?: 1,
            mistakeCount = mistakeCount,
            mistakeEventId = mistakeEventId,
            isMistakeActive = isMistakeActive,
            lastMistakeSpoken = lastMistakeSpoken,
            lastMistakeAyah = lastMistakeAyah,
            lastMatchedWord = lastMatchedWord
        )
    }

    fun loadVerses(
        verses: List<QuranVerse>,
        titleAr: String,
        titleEn: String,
        startAtSurah: Int? = null,
        startAtAyah: Int? = null
    ): ProgressiveRecitationState {
        currentTitleAr = titleAr
        currentTitleEn = titleEn
        loadedVerses = verses

        val flat = mutableListOf<ExpectedPageWord>()
        var lastSurahSeen = -1
        for (v in verses) {
            val rawTokens = v.textUthmani.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            if (rawTokens.isEmpty()) continue
            val isFirstSurahStart = (v.surahNumber != lastSurahSeen) && v.numberInSurah == 1
            lastSurahSeen = v.surahNumber

            rawTokens.forEachIndexed { wordIdx, rawWord ->
                val norm = QuranArabicPhoneticNormalizer.normalize(rawWord)
                    .replace(" ", "")
                    .ifBlank { rawWord }
                flat.add(
                    ExpectedPageWord(
                        globalIndex = flat.size,
                        surahNumber = v.surahNumber,
                        ayahNumber = v.numberInSurah,
                        wordIndexInAyah = wordIdx,
                        displayUthmani = rawWord,
                        normalizedToken = norm,
                        isLastWordOfAyah = wordIdx == rawTokens.lastIndex,
                        isFirstWordOfSurah = isFirstSurahStart && wordIdx == 0
                    )
                )
            }
        }

        expectedWords = flat
        revealedCount = if (startAtAyah != null) {
            val idx = expectedWords.indexOfFirst { word ->
                word.ayahNumber == startAtAyah && (startAtSurah == null || word.surahNumber == startAtSurah)
            }
            if (idx > 0) idx else 0
        } else {
            0
        }
        mistakeCount = 0
        mistakeEventId = 0
        isMistakeActive = false
        lastMistakeSpoken = ""
        lastMistakeAyah = expectedWords.getOrNull(revealedCount)?.ayahNumber ?: 1
        lastMatchedWord = ""
        lastTokens = emptyList()
        consumedTokenCount = 0
        tokenMatchedExpectedIdx.clear()
        lockedCommittedTokens = emptyList()
        lastFinalizedSegmentTokens = emptyList()
        return getState()
    }

    fun jumpToAyah(surahNumber: Int, ayahNumber: Int): ProgressiveRecitationState {
        val idx = expectedWords.indexOfFirst { it.surahNumber == surahNumber && it.ayahNumber == ayahNumber }
        if (idx >= 0) {
            revealedCount = idx
            isMistakeActive = false
            lastMistakeSpoken = ""
            lastMistakeAyah = ayahNumber
            consumedTokenCount = lastTokens.size
            while (tokenMatchedExpectedIdx.size < consumedTokenCount) {
                tokenMatchedExpectedIdx.add(-1)
            }
        }
        return getState()
    }

    fun reset(): ProgressiveRecitationState {
        revealedCount = 0
        mistakeCount = 0
        isMistakeActive = false
        lastMistakeSpoken = ""
        lastMistakeAyah = expectedWords.firstOrNull()?.ayahNumber ?: 1
        lastMatchedWord = ""
        lastTokens = emptyList()
        consumedTokenCount = 0
        tokenMatchedExpectedIdx.clear()
        lockedCommittedTokens = emptyList()
        lastFinalizedSegmentTokens = emptyList()
        return getState()
    }

    /**
     * Reveals only up to [revealedCount] without skipping unrecited words. Useful if a user asks
     * for a single-word nudge when genuinely stuck (explicit user click, never automatic).
     */
    fun nudgeRevealSingleWord(): ProgressiveRecitationState {
        if (revealedCount < expectedWords.size) {
            lastMatchedWord = expectedWords[revealedCount].displayUthmani
            revealedCount += 1
            isMistakeActive = false
            lastMistakeSpoken = ""
        }
        return getState()
    }

    /**
     * Evaluates ranked live STT hypotheses (up to 5 candidates from SpeechRecognizer) against
     * the unrevealed frontier so matching words write IMMEDIATELY with zero lag and minimal STT typos.
     *
     * Picks whichever hypothesis best aligns with the expected Quranic words at `expectedWords[revealedCount]`,
     * while preserving strict mistake detection when the user genuinely recites a wrong word.
     */
    fun processLiveRecognition(
        committedTranscript: String,
        activeHypotheses: List<String>,
        isFinalResult: Boolean
    ): ProgressiveRecitationState {
        if (expectedWords.isEmpty()) return getState()
        if (committedTranscript.isBlank() && lockedCommittedTokens.isNotEmpty()) {
            lockedCommittedTokens = emptyList()
            lastFinalizedSegmentTokens = emptyList()
        }

        val cleanedCandidates = activeHypotheses.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleanedCandidates.isEmpty()) {
            return if (committedTranscript.isNotBlank()) {
                processTranscript(committedTranscript, isPartialStreaming = !isFinalResult)
            } else {
                getState()
            }
        }

        val prefixStr = if (lockedCommittedTokens.isNotEmpty()) {
            lockedCommittedTokens.joinToString(" ")
        } else {
            committedTranscript.trim()
        }

        val candidatePairs = cleanedCandidates.map { hyp ->
            val full = if (prefixStr.isBlank()) hyp else "$prefixStr $hyp"
            hyp to full
        }

        val chosenPair = if (candidatePairs.size == 1) {
            candidatePairs.first()
        } else {
            val bestFull = selectBestHypothesis(candidatePairs.map { it.second }, isPartialStreaming = !isFinalResult)
            candidatePairs.firstOrNull { it.second == bestFull } ?: candidatePairs.first()
        }

        val resultState = processTranscript(chosenPair.second, isPartialStreaming = !isFinalResult)

        if (isFinalResult) {
            val hypTokens = QuranArabicPhoneticNormalizer.tokenize(chosenPair.first)
            if (hypTokens.isNotEmpty()) {
                val isSupersetOfPrevious = lastFinalizedSegmentTokens.isNotEmpty() &&
                    hypTokens.size >= lastFinalizedSegmentTokens.size &&
                    hypTokens.subList(0, lastFinalizedSegmentTokens.size) == lastFinalizedSegmentTokens
                if (isSupersetOfPrevious && lockedCommittedTokens.size >= lastFinalizedSegmentTokens.size) {
                    lockedCommittedTokens = lockedCommittedTokens.dropLast(lastFinalizedSegmentTokens.size) + hypTokens
                } else if (hypTokens != lastFinalizedSegmentTokens) {
                    lockedCommittedTokens = lockedCommittedTokens + hypTokens
                }
                lastFinalizedSegmentTokens = hypTokens
            }
        }

        return resultState
    }

    private fun computeCommonPrefix(newTokens: List<String>): Int {
        var commonPrefix = 0
        val limit = minOf(lastTokens.size, newTokens.size, consumedTokenCount)
        while (commonPrefix < limit) {
            val prevTok = lastTokens[commonPrefix]
            val currTok = newTokens[commonPrefix]
            val matchedExpIdx = tokenMatchedExpectedIdx.getOrNull(commonPrefix) ?: -1
            val stillMatchesSameExpected = matchedExpIdx in expectedWords.indices &&
                wordsMatch(currTok, expectedWords[matchedExpIdx].normalizedToken)
            if (prevTok == currTok || stillMatchesSameExpected || wordsMatch(currTok, prevTok)) {
                commonPrefix += 1
            } else {
                break
            }
        }
        return commonPrefix
    }

    private fun selectBestHypothesis(
        candidates: List<String>,
        isPartialStreaming: Boolean
    ): String {
        var bestCandidate = candidates.first()
        var bestAdvance = Int.MIN_VALUE
        var bestMistakes = Int.MAX_VALUE

        for (candidate in candidates) {
            val tokens = QuranArabicPhoneticNormalizer.tokenize(candidate)
            val commonPrefix = computeCommonPrefix(tokens)

            var simRevealed = revealedCount
            var simMistakes = 0
            var idx = commonPrefix
            while (idx < tokens.size && simRevealed < expectedWords.size) {
                val spoken = tokens[idx]
                val target = expectedWords[simRevealed]
                when {
                    wordsMatch(spoken, target.normalizedToken) -> {
                        simRevealed += 1
                        idx += 1
                    }
                    idx + 1 < tokens.size && wordsMatch(spoken + tokens[idx + 1], target.normalizedToken) -> {
                        simRevealed += 1
                        idx += 2
                    }
                    simRevealed + 1 < expectedWords.size &&
                        wordsMatch(spoken, target.normalizedToken + expectedWords[simRevealed + 1].normalizedToken) -> {
                        simRevealed += 2
                        idx += 1
                    }
                    isPartialStreaming && idx == tokens.lastIndex -> {
                        break
                    }
                    simRevealed > 0 && wordsMatch(spoken, expectedWords[simRevealed - 1].normalizedToken) -> {
                        idx += 1
                    }
                    else -> {
                        simMistakes += 1
                        idx += 1
                    }
                }
            }

            val advance = simRevealed - revealedCount
            if (advance > bestAdvance || (advance == bestAdvance && simMistakes < bestMistakes)) {
                bestAdvance = advance
                bestMistakes = simMistakes
                bestCandidate = candidate
            }
        }
        return bestCandidate
    }

    /**
     * Evaluates an incoming Arabic speech transcript against the unrevealed cursor frontier.
     *
     * @param fullTranscript accumulated transcript from STT or manual dictation.
     * @param isPartialStreaming true while Android SpeechRecognizer is still emitting partial hypotheses
     *        mid-utterance; reveals matching words immediately while preventing premature mistake beeps
     *        on an unstable/incomplete trailing spoken word.
     */
    fun processTranscript(
        fullTranscript: String,
        isPartialStreaming: Boolean = false
    ): ProgressiveRecitationState {
        if (expectedWords.isEmpty()) return getState()
        val newTokens = QuranArabicPhoneticNormalizer.tokenize(fullTranscript)
        if (newTokens.isEmpty()) {
            lastTokens = emptyList()
            consumedTokenCount = 0
            tokenMatchedExpectedIdx.clear()
            return getState()
        }

        // Compute how far the already-consumed prefix still agrees with newTokens
        // (tolerating harmless STT revisions of already-matched words like "الحمد الله" -> "الحمد لله")
        val commonPrefix = computeCommonPrefix(newTokens)
        if (tokenMatchedExpectedIdx.size > commonPrefix) {
            tokenMatchedExpectedIdx = tokenMatchedExpectedIdx.subList(0, commonPrefix).toMutableList()
        }
        while (tokenMatchedExpectedIdx.size < commonPrefix) {
            tokenMatchedExpectedIdx.add(-1)
        }
        var idx = commonPrefix

        while (idx < newTokens.size) {
            if (revealedCount >= expectedWords.size) {
                while (tokenMatchedExpectedIdx.size < newTokens.size) {
                    tokenMatchedExpectedIdx.add(-1)
                }
                idx = newTokens.size
                break
            }

            val spoken = newTokens[idx]
            val target = expectedWords[revealedCount]

            // 1) Direct 1-to-1 phonetic/Uthmani word match -> REVEAL IMMEDIATELY
            if (wordsMatch(spoken, target.normalizedToken)) {
                lastMatchedWord = target.displayUthmani
                tokenMatchedExpectedIdx.add(revealedCount)
                revealedCount += 1
                isMistakeActive = false
                lastMistakeSpoken = ""
                idx += 1
                continue
            }

            // 2) Two spoken STT tokens merged into one Uthmani compound word (e.g. "يا أيها" -> "يأيها", "و الله" -> "والله")
            if (idx + 1 < newTokens.size) {
                val combinedSpoken = spoken + newTokens[idx + 1]
                if (wordsMatch(combinedSpoken, target.normalizedToken)) {
                    lastMatchedWord = target.displayUthmani
                    tokenMatchedExpectedIdx.add(revealedCount)
                    tokenMatchedExpectedIdx.add(revealedCount)
                    revealedCount += 1
                    isMistakeActive = false
                    lastMistakeSpoken = ""
                    idx += 2
                    continue
                }
            }

            // 3) One spoken STT token covering two consecutive short Uthmani tokens (e.g. "الحمدلله" -> "الحمد لله", "مالكم" -> "ما لكم")
            if (revealedCount + 1 < expectedWords.size) {
                val nextTarget = expectedWords[revealedCount + 1]
                val combinedExpected = target.normalizedToken + nextTarget.normalizedToken
                if (wordsMatch(spoken, combinedExpected)) {
                    lastMatchedWord = "${target.displayUthmani} ${nextTarget.displayUthmani}"
                    tokenMatchedExpectedIdx.add(revealedCount)
                    revealedCount += 2
                    isMistakeActive = false
                    lastMistakeSpoken = ""
                    idx += 1
                    continue
                }
            }

            // 4) During live partial streaming, the trailing word is still being spoken or revised by Android STT.
            //    Wait cleanly without consuming or firing a false mistake beep until the next word arrives or segment finalizes.
            val isTrailingToken = idx == newTokens.lastIndex
            if (isPartialStreaming && isTrailingToken) {
                break
            }

            // 5) Gracefully absorb an accidental immediate repetition of the just-revealed word without advancing or beeping
            if (revealedCount > 0 && wordsMatch(spoken, expectedWords[revealedCount - 1].normalizedToken)) {
                tokenMatchedExpectedIdx.add(revealedCount - 1)
                idx += 1
                continue
            }

            // 6) Genuine mismatch: DO NOT advance/reveal expectedWords[revealedCount], emit mistake event!
            isMistakeActive = true
            mistakeCount += 1
            mistakeEventId += 1
            lastMistakeSpoken = spoken
            lastMistakeAyah = target.ayahNumber
            tokenMatchedExpectedIdx.add(-1)
            idx += 1
        }

        lastTokens = newTokens
        consumedTokenCount = idx
        return getState()
    }

    private fun wordsMatch(spokenNorm: String, expectedNorm: String): Boolean {
        if (spokenNorm == expectedNorm) return true
        if (spokenNorm.isBlank() || expectedNorm.isBlank()) return false

        // High-frequency Quranic STT equivalences (e.g., "الحمد الله" for "الحمد لله", "ملك" for "مالك")
        if ((spokenNorm == "الله" && expectedNorm == "لله") ||
            (spokenNorm == "ملك" && expectedNorm == "مالك") ||
            (spokenNorm == "مالك" && expectedNorm == "ملك")
        ) {
            return true
        }

        val sim = QuranRecitationAssessmentEngine.wordSimilarity(spokenNorm, expectedNorm)
        val threshold = when {
            expectedNorm.length <= 2 -> 0.99f
            expectedNorm.length <= 4 -> 0.78f
            else -> 0.76f
        }
        if (sim >= threshold) return true

        // Quranic phonetic consonant closeness (e.g. ص/س in الصراط, ض/ظ in الضالين, ذ/ز, ث/س, ت/ط)
        // Guarded by raw similarity >= 0.65 so genuinely wrong words like الكافرين vs العالمين are NEVER accepted!
        if (expectedNorm.length >= 4 && spokenNorm.length >= 4 && sim >= 0.65f) {
            val spokenSkel = phoneticSkeleton(spokenNorm)
            val expectedSkel = phoneticSkeleton(expectedNorm)
            if (spokenSkel == expectedSkel ||
                QuranRecitationAssessmentEngine.wordSimilarity(spokenSkel, expectedSkel) >= 0.90f
            ) {
                return true
            }
        }

        // Optional leading vocative/conjunction Uthmani Alif flexibility (e.g., يا vs يأ, ال vs ل)
        val trimmedExpected = expectedNorm.removePrefix("و").removePrefix("ف")
        val trimmedSpoken = spokenNorm.removePrefix("و").removePrefix("ف")
        if (spokenNorm.firstOrNull() == expectedNorm.firstOrNull() &&
            trimmedSpoken.isNotEmpty() &&
            trimmedExpected.isNotEmpty() &&
            QuranRecitationAssessmentEngine.wordSimilarity(trimmedSpoken, trimmedExpected) >= 0.85f
        ) {
            return true
        }
        return false
    }

    private fun phoneticSkeleton(word: String): String {
        val sb = StringBuilder(word.length)
        for (ch in word) {
            sb.append(
                when (ch) {
                    'ص', 'ث' -> 'س'
                    'ظ' -> 'ض'
                    'ذ', 'ز' -> 'د'
                    'ط' -> 'ت'
                    else -> ch
                }
            )
        }
        return sb.toString()
    }
}
