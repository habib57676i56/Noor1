package com.example.domain.quran

import com.example.domain.model.QuranVerse
import kotlin.math.roundToInt

/**
 * Single immutable Uthmani Quranic word belonging to the active Mushaf page or Surah scope.
 * Standalone Quranic Waqf/Mu'anaqah annotation marks (e.g. `ۛ`, `ۖ`, `ۗ`, `ۚ`, `۞`, `۩`) are preserved
 * visually inside `displayUthmani` on adjacent speakable words so they never block recitation matching.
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
 * Per-word recitation outcome tracked live during "Write-As-I-Recite" (يكتب وراي)
 * and surfaced in full detail in the Smart Shatibiyyah Post-Stop Evaluation Report.
 */
enum class WordTasmiaStatus {
    HIDDEN,
    CORRECT,
    MISTAKE_SUBSTITUTED,
    SKIPPED_OMITTED,
    NUDGED_HINT
}

data class TasmiaMistakeEntry(
    val wordGlobalIndex: Int,
    val surahNumber: Int,
    val ayahNumber: Int,
    val expectedUthmani: String,
    val spokenWord: String?,
    val status: WordTasmiaStatus
)

data class ProgressiveWordReview(
    val word: ExpectedPageWord,
    val status: WordTasmiaStatus,
    val spokenWord: String? = null
)

/**
 * Comprehensive Smart Shatibiyyah-style Post-Stop Evaluation Report displayed immediately
 * when the reciter stops Tasmia ("عند التوقف عن التسميع يفرجي الكلمات والأخطاء وكل شيء").
 */
data class ProgressiveSessionReport(
    val scopeTitleAr: String,
    val scopeTitleEn: String,
    val surahNumber: Int,
    val fromAyah: Int,
    val toAyah: Int,
    val totalWordsInScope: Int,
    val reachedWordCount: Int,
    val correctCount: Int,
    val mistakeCount: Int,
    val skippedCount: Int,
    val hintCount: Int,
    val accuracyPercent: Int,
    val gradeAr: String,
    val gradeEn: String,
    val summaryAr: String,
    val summaryEn: String,
    val wordReviews: List<ProgressiveWordReview>,
    val mistakes: List<TasmiaMistakeEntry>,
    val fullSpokenTranscript: String,
    val isCompleted: Boolean,
    val tajweedAudit: TajweedSessionAudit = TajweedSessionAudit()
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
    val skippedCount: Int = 0,
    val correctCount: Int = 0,
    val mistakeEventId: Int = 0,
    val isMistakeActive: Boolean = false,
    val lastMistakeSpoken: String = "",
    val lastMistakeAyah: Int = 1,
    val lastMatchedWord: String = "",
    val wordStatuses: Map<Int, WordTasmiaStatus> = emptyMap(),
    val wordMistakeSpoken: Map<Int, String> = emptyMap()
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
 * Pure-Kotlin Smart Shatibiyyah-grade Progressive Quran Tasmia Engine across ALL 114 Surahs
 * and ALL 604 Madinah Mushaf pages.
 *
 * Key Capabilities:
 * 1. Canonical Uthmani Preservation: Attaches standalone Waqf/Mu'anaqah marks (`ۛ`, `ۖ`, `ۗ`, `ۚ`, `۞`, `۩`)
 *    onto adjacent words' `displayUthmani` so pause signs NEVER block recitation progress.
 * 2. Natural Waqf & Ibtida' (الوقف والابتداء): Pausing mid-verse and resuming — either directly from the
 *    next word or by repeating the previous 1–8 words — is absorbed seamlessly with ZERO false errors.
 * 3. Huruf Muqatta'at Phonetic Matching: Understands spoken forms like "ألف لام ميم" for `الم`, "ياسين" for `يس`, etc.
 * 4. Anti-Cascade Lookahead Re-Sync: If the reciter skips 1–3 words or substitutes 1 word and keeps reciting
 *    ahead accurately, the engine logs the exact missed/wrong word(s) and re-syncs immediately instead of
 *    deadlocking in cascading error beeps.
 * 5. Strict Single-Word Freeze: If the reciter says a wrong word and stops to fix it, the cursor holds at that
 *    word and triggers a mistake alert until they correct it or continue past it.
 * 6. Full Post-Stop Shatibiyyah Evaluation Report (`finalizeStopSessionReport`): Produces a complete word-by-word
 *    color-coded review, accuracy %, grade, and actionable mistakes list immediately upon stopping.
 */
class ProgressiveRecitationTracker {

    private var currentTitleAr: String = "سورة الفاتحة"
    private var currentTitleEn: String = "Al-Fatihah"
    private var loadedVerses: List<QuranVerse> = emptyList()
    private var expectedWords: List<ExpectedPageWord> = emptyList()
    private var sessionStartIndex: Int = 0
    private var revealedCount: Int = 0
    private var mistakeCount: Int = 0
    private var mistakeEventId: Int = 0
    private var isMistakeActive: Boolean = false
    private var lastMistakeSpoken: String = ""
    private var lastMistakeAyah: Int = 1
    private var lastMatchedWord: String = ""

    private val wordStatuses: MutableMap<Int, WordTasmiaStatus> = LinkedHashMap()
    private val wordMistakeSpoken: MutableMap<Int, String> = LinkedHashMap()
    private val matchedSpokenByWordIndex: MutableMap<Int, String> = LinkedHashMap()
    private var claritySamplesSum: Long = 0L
    private var claritySamplesCount: Int = 0

    private var lastTokens: List<String> = emptyList()
    private var consumedTokenCount: Int = 0
    private var tokenMatchedExpectedIdx: MutableList<Int> = mutableListOf()
    private var lockedCommittedTokens: List<String> = emptyList()
    private var lastFinalizedSegmentTokens: List<String> = emptyList()

    /**
     * Records a live Voice Clarity sample (0–100%) from the real Android SpeechRecognizer RMS & confidence
     * so the Post-Stop Tajweed & Voice Clarity Report reflects the true acoustic quality of the session.
     */
    fun recordVoiceClaritySample(scorePercent: Int) {
        if (scorePercent <= 0) return
        claritySamplesSum += scorePercent.coerceIn(1, 100).toLong()
        claritySamplesCount += 1
    }

    fun averageVoiceClarityPercent(): Int {
        return if (claritySamplesCount <= 0) 0
        else (claritySamplesSum.toFloat() / claritySamplesCount.toFloat()).roundToInt().coerceIn(0, 100)
    }

    fun getState(): ProgressiveRecitationState {
        val currentTarget = expectedWords.getOrNull(revealedCount) ?: expectedWords.lastOrNull()
        val correctCnt = wordStatuses.values.count { it == WordTasmiaStatus.CORRECT }
        val skippedCnt = wordStatuses.values.count { it == WordTasmiaStatus.SKIPPED_OMITTED }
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
            skippedCount = skippedCnt,
            correctCount = correctCnt,
            mistakeEventId = mistakeEventId,
            isMistakeActive = isMistakeActive,
            lastMistakeSpoken = lastMistakeSpoken,
            lastMistakeAyah = lastMistakeAyah,
            lastMatchedWord = lastMatchedWord,
            wordStatuses = wordStatuses.toMap(),
            wordMistakeSpoken = wordMistakeSpoken.toMap()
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

            // Merge standalone Waqf/Mu'anaqah/Hizb signs (e.g. `ۛ`, `ۖ`, `ۗ`, `ۚ`, `۞`, `۩`) onto
            // adjacent speakable words so canonical Uthmani display is 100% preserved while NEVER
            // treating an unpronounceable pause mark as an expected spoken word.
            val speakableWords = mutableListOf<Pair<String, String>>() // (displayUthmani, normalizedToken)
            var pendingLeadingMark = ""

            for (rawWord in rawTokens) {
                val norm = QuranArabicPhoneticNormalizer.normalize(rawWord).replace(" ", "")
                if (norm.isBlank()) {
                    if (speakableWords.isNotEmpty()) {
                        val lastIdx = speakableWords.lastIndex
                        val (prevDisp, prevNorm) = speakableWords[lastIdx]
                        speakableWords[lastIdx] = "$prevDisp $rawWord" to prevNorm
                    } else {
                        pendingLeadingMark = if (pendingLeadingMark.isBlank()) rawWord else "$pendingLeadingMark $rawWord"
                    }
                } else {
                    val fullDisp = if (pendingLeadingMark.isNotBlank()) {
                        val combined = "$pendingLeadingMark $rawWord"
                        pendingLeadingMark = ""
                        combined
                    } else {
                        rawWord
                    }
                    speakableWords.add(fullDisp to norm)
                }
            }

            if (speakableWords.isEmpty()) continue

            speakableWords.forEachIndexed { wordIdx, (displayUthmani, normToken) ->
                flat.add(
                    ExpectedPageWord(
                        globalIndex = flat.size,
                        surahNumber = v.surahNumber,
                        ayahNumber = v.numberInSurah,
                        wordIndexInAyah = wordIdx,
                        displayUthmani = displayUthmani,
                        normalizedToken = normToken,
                        isLastWordOfAyah = wordIdx == speakableWords.lastIndex,
                        isFirstWordOfSurah = isFirstSurahStart && wordIdx == 0
                    )
                )
            }
        }

        expectedWords = flat
        val startIdx = if (startAtAyah != null) {
            val idx = expectedWords.indexOfFirst { word ->
                word.ayahNumber == startAtAyah && (startAtSurah == null || word.surahNumber == startAtSurah)
            }
            if (idx > 0) idx else 0
        } else {
            0
        }
        sessionStartIndex = startIdx
        revealedCount = startIdx
        mistakeCount = 0
        mistakeEventId = 0
        isMistakeActive = false
        lastMistakeSpoken = ""
        lastMistakeAyah = expectedWords.getOrNull(revealedCount)?.ayahNumber ?: 1
        lastMatchedWord = ""
        wordStatuses.clear()
        wordMistakeSpoken.clear()
        matchedSpokenByWordIndex.clear()
        claritySamplesSum = 0L
        claritySamplesCount = 0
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
            sessionStartIndex = idx
            revealedCount = idx
            isMistakeActive = false
            lastMistakeSpoken = ""
            lastMistakeAyah = ayahNumber
            // Clear statuses from the jump target onward so re-reciting starts clean
            wordStatuses.keys.filter { it >= idx }.forEach { wordStatuses.remove(it) }
            wordMistakeSpoken.keys.filter { it >= idx }.forEach { wordMistakeSpoken.remove(it) }
            matchedSpokenByWordIndex.keys.filter { it >= idx }.forEach { matchedSpokenByWordIndex.remove(it) }
            consumedTokenCount = lastTokens.size
            while (tokenMatchedExpectedIdx.size < consumedTokenCount) {
                tokenMatchedExpectedIdx.add(-1)
            }
        }
        return getState()
    }

    fun reset(): ProgressiveRecitationState {
        sessionStartIndex = 0
        revealedCount = 0
        mistakeCount = 0
        isMistakeActive = false
        lastMistakeSpoken = ""
        lastMistakeAyah = expectedWords.firstOrNull()?.ayahNumber ?: 1
        lastMatchedWord = ""
        wordStatuses.clear()
        wordMistakeSpoken.clear()
        matchedSpokenByWordIndex.clear()
        claritySamplesSum = 0L
        claritySamplesCount = 0
        lastTokens = emptyList()
        consumedTokenCount = 0
        tokenMatchedExpectedIdx.clear()
        lockedCommittedTokens = emptyList()
        lastFinalizedSegmentTokens = emptyList()
        return getState()
    }

    /**
     * Reveals only one word as an explicit user-requested hint (`نُبذة / تلميح`).
     */
    fun nudgeRevealSingleWord(): ProgressiveRecitationState {
        if (revealedCount < expectedWords.size) {
            wordStatuses[revealedCount] = WordTasmiaStatus.NUDGED_HINT
            lastMatchedWord = expectedWords[revealedCount].displayUthmani
            revealedCount += 1
            isMistakeActive = false
            lastMistakeSpoken = ""
        }
        return getState()
    }

    /**
     * Evaluates ranked live STT hypotheses (up to 5 candidates from SpeechRecognizer) against
     * the unrevealed frontier with zero-lag writing and automatic segment-overlap deduplication.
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
            val full = mergePrefixAndHypothesis(prefixStr, hyp)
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
                val alreadyCoversCommitted = lockedCommittedTokens.isNotEmpty() &&
                    hypTokens.size >= lockedCommittedTokens.size &&
                    hypTokens.subList(0, lockedCommittedTokens.size) == lockedCommittedTokens
                if (alreadyCoversCommitted) {
                    lockedCommittedTokens = hypTokens
                } else if (isSupersetOfPrevious && lockedCommittedTokens.size >= lastFinalizedSegmentTokens.size) {
                    lockedCommittedTokens = lockedCommittedTokens.dropLast(lastFinalizedSegmentTokens.size) + hypTokens
                } else if (hypTokens != lastFinalizedSegmentTokens) {
                    lockedCommittedTokens = lockedCommittedTokens + hypTokens
                }
                lastFinalizedSegmentTokens = hypTokens
            }
        }

        return resultState
    }

    /**
     * Prevents duplicated phrases when Android 13+ segmented SpeechRecognizer re-emits
     * the already-committed prefix inside the new hypothesis.
     */
    private fun mergePrefixAndHypothesis(prefixStr: String, hypothesis: String): String {
        if (prefixStr.isBlank()) return hypothesis
        val prefixTokens = QuranArabicPhoneticNormalizer.tokenize(prefixStr)
        val hypTokens = QuranArabicPhoneticNormalizer.tokenize(hypothesis)
        if (prefixTokens.isEmpty() || hypTokens.isEmpty()) {
            return "$prefixStr $hypothesis".trim()
        }
        // Case A: hypothesis already starts with the entire committed prefix
        if (hypTokens.size >= prefixTokens.size &&
            prefixTokens.indices.all { i -> wordsMatch(hypTokens[i], prefixTokens[i]) }
        ) {
            return hypothesis
        }
        // Case B: hypothesis starts with the exact previous finalized segment tail
        if (lastFinalizedSegmentTokens.isNotEmpty() &&
            hypTokens.size >= lastFinalizedSegmentTokens.size &&
            prefixTokens.size >= lastFinalizedSegmentTokens.size &&
            lastFinalizedSegmentTokens.indices.all { i -> wordsMatch(hypTokens[i], lastFinalizedSegmentTokens[i]) }
        ) {
            val trimmedPrefix = prefixTokens.dropLast(lastFinalizedSegmentTokens.size).joinToString(" ")
            return if (trimmedPrefix.isBlank()) hypothesis else "$trimmedPrefix $hypothesis"
        }
        return "$prefixStr $hypothesis"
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
                val muqattaatLen = matchHurufMuqattaatLength(tokens, idx, target.normalizedToken)
                when {
                    muqattaatLen > 0 -> {
                        simRevealed += 1
                        idx += muqattaatLen
                    }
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
                    findWaqfOverlapConsumeCount(tokens, idx, simRevealed) > 0 -> {
                        idx += findWaqfOverlapConsumeCount(tokens, idx, simRevealed)
                    }
                    else -> {
                        // Lookahead check for simulation scoring
                        val lookaheadSkip = findConfirmedLookaheadSkip(tokens, idx, simRevealed, isMistakeCurrentlyActive = false)
                        if (lookaheadSkip > 0) {
                            simMistakes += lookaheadSkip
                            simRevealed += lookaheadSkip + 1
                            idx += 1
                        } else {
                            simMistakes += 1
                            idx += 1
                        }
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
     * Handles:
     * - Huruf Muqatta'at multi-word spoken forms (`ألف لام ميم` -> `الم`)
     * - Direct, split-token, and merged-token Uthmani matches
     * - Multi-word Waqf & Ibtida' breath-pause overlaps (repeating 1–8 prior words with ZERO mistakes)
     * - Anti-cascade lookahead re-sync when the reciter skips or mispronounces a word and keeps going
     * - Strict cursor hold when an isolated mistake is spoken without continuation
     */
    fun processTranscript(
        fullTranscript: String,
        isPartialStreaming: Boolean = false
    ): ProgressiveRecitationState {
        if (expectedWords.isEmpty()) return getState()
        val tokenPairs = tokenizeWithRaw(fullTranscript)
        if (tokenPairs.isEmpty()) {
            lastTokens = emptyList()
            consumedTokenCount = 0
            tokenMatchedExpectedIdx.clear()
            return getState()
        }
        val newTokens = tokenPairs.map { it.first }
        val rawDisplayTokens = tokenPairs.map { it.second }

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
            val rawSpoken = rawDisplayTokens[idx]
            val target = expectedWords[revealedCount]

            // 0) Huruf Muqatta'at multi-token spoken match (e.g. "ألف لام ميم" -> "الم", "يا سين" -> "يس")
            val muqattaatLen = matchHurufMuqattaatLength(newTokens, idx, target.normalizedToken)
            if (muqattaatLen > 0) {
                wordStatuses[revealedCount] = WordTasmiaStatus.CORRECT
                matchedSpokenByWordIndex[revealedCount] = rawDisplayTokens.subList(idx, (idx + muqattaatLen).coerceAtMost(rawDisplayTokens.size)).joinToString(" ")
                lastMatchedWord = target.displayUthmani
                repeat(muqattaatLen) { tokenMatchedExpectedIdx.add(revealedCount) }
                revealedCount += 1
                isMistakeActive = false
                lastMistakeSpoken = ""
                idx += muqattaatLen
                continue
            }
            if (isPartialStreaming && isHurufMuqattaatPrefix(newTokens, idx, target.normalizedToken)) {
                break
            }

            // 1) Direct 1-to-1 phonetic/Uthmani word match -> REVEAL IMMEDIATELY
            if (wordsMatch(spoken, target.normalizedToken)) {
                wordStatuses[revealedCount] = WordTasmiaStatus.CORRECT
                matchedSpokenByWordIndex[revealedCount] = rawSpoken
                lastMatchedWord = target.displayUthmani
                tokenMatchedExpectedIdx.add(revealedCount)
                revealedCount += 1
                isMistakeActive = false
                lastMistakeSpoken = ""
                idx += 1
                continue
            }

            // 2) Two spoken STT tokens merged into one Uthmani compound word (e.g. "يا أيها" -> "يأيها", "لل متقين" -> "للمتقين")
            if (idx + 1 < newTokens.size) {
                val combinedSpoken = spoken + newTokens[idx + 1]
                if (wordsMatch(combinedSpoken, target.normalizedToken)) {
                    wordStatuses[revealedCount] = WordTasmiaStatus.CORRECT
                    matchedSpokenByWordIndex[revealedCount] = "${rawDisplayTokens[idx]} ${rawDisplayTokens[idx + 1]}"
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

            // 3) One spoken STT token covering two consecutive short Uthmani tokens (e.g. "الحمدلله" -> "الحمد لله", "لاريب" -> "لا ريب")
            if (revealedCount + 1 < expectedWords.size) {
                val nextTarget = expectedWords[revealedCount + 1]
                val combinedExpected = target.normalizedToken + nextTarget.normalizedToken
                if (wordsMatch(spoken, combinedExpected)) {
                    wordStatuses[revealedCount] = WordTasmiaStatus.CORRECT
                    wordStatuses[revealedCount + 1] = WordTasmiaStatus.CORRECT
                    matchedSpokenByWordIndex[revealedCount] = rawSpoken
                    matchedSpokenByWordIndex[revealedCount + 1] = rawSpoken
                    lastMatchedWord = "${target.displayUthmani} ${nextTarget.displayUthmani}"
                    tokenMatchedExpectedIdx.add(revealedCount)
                    revealedCount += 2
                    isMistakeActive = false
                    lastMistakeSpoken = ""
                    idx += 1
                    continue
                }
            }

            // 4) During live partial streaming, hold the unstable trailing word without firing premature beeps
            val isTrailingToken = idx == newTokens.lastIndex
            if (isPartialStreaming && isTrailingToken) {
                break
            }

            // 5) Natural Waqf & Ibtida' (الوقف والابتداء):
            //    When a reciter pauses mid-verse and restarts by repeating 1..8 already-revealed words
            //    (e.g. "ذلك الكتاب لا ريب" [pause] "لا ريب فيه هدى للمتقين"), absorb the overlap silently!
            val overlapConsume = findWaqfOverlapConsumeCount(newTokens, idx, revealedCount)
            if (overlapConsume > 0) {
                repeat(overlapConsume) { offset ->
                    val matchedBackIdx = (revealedCount - overlapConsume + offset).coerceAtLeast(0)
                    tokenMatchedExpectedIdx.add(matchedBackIdx)
                }
                isMistakeActive = false
                lastMistakeSpoken = ""
                idx += overlapConsume
                continue
            }
            // If streaming and trailing token might be the start of a multi-word Waqf repeat, wait cleanly
            if (isPartialStreaming && isPotentialWaqfRepeatPrefix(newTokens, idx, revealedCount)) {
                break
            }

            // 6A) Smart Shatibiyyah Lookahead Re-Sync (Skipped 1..3 words followed by confirmed accurate continuation):
            //     Records the exact skipped/wrong word(s) for the post-stop report and IMMEDIATELY re-syncs ahead
            //     so recitation NEVER deadlocks in cascading "خطأ خطأ خطأ"!
            val confirmedSkip = findConfirmedLookaheadSkip(newTokens, idx, revealedCount, isMistakeActive)
            if (confirmedSkip > 0) {
                for (s in revealedCount until (revealedCount + confirmedSkip)) {
                    if (s == revealedCount && isMistakeActive && lastMistakeSpoken.isNotBlank()) {
                        // Upgrade the previously flagged mistake at this cursor into a recorded substitution
                        wordStatuses[s] = WordTasmiaStatus.MISTAKE_SUBSTITUTED
                        wordMistakeSpoken[s] = lastMistakeSpoken
                    } else {
                        wordStatuses[s] = WordTasmiaStatus.SKIPPED_OMITTED
                        mistakeCount += 1
                        mistakeEventId += 1
                    }
                }
                val landedIdx = revealedCount + confirmedSkip
                wordStatuses[landedIdx] = WordTasmiaStatus.CORRECT
                matchedSpokenByWordIndex[landedIdx] = rawSpoken
                lastMatchedWord = expectedWords[landedIdx].displayUthmani
                tokenMatchedExpectedIdx.add(landedIdx)
                revealedCount = landedIdx + 1
                isMistakeActive = false
                lastMistakeSpoken = ""
                idx += 1
                continue
            }

            // 6B) Confirmed 1-to-1 Substitution Recovery:
            //     If `spoken` does NOT match `expected[revealedCount]` BUT the very next spoken word
            //     cleanly matches `expected[revealedCount + 1]` (or its Huruf Muqatta'at), we KNOW the
            //     reciter substituted 1 word and moved on accurately -> log the exact substitution & advance!
            if (idx + 1 < newTokens.size && revealedCount + 1 < expectedWords.size) {
                val nextTargetNorm = expectedWords[revealedCount + 1].normalizedToken
                val nextMatches = wordsMatch(newTokens[idx + 1], nextTargetNorm) ||
                    matchHurufMuqattaatLength(newTokens, idx + 1, nextTargetNorm) > 0
                if (nextMatches) {
                    wordStatuses[revealedCount] = WordTasmiaStatus.MISTAKE_SUBSTITUTED
                    wordMistakeSpoken[revealedCount] = rawSpoken
                    mistakeCount += 1
                    mistakeEventId += 1
                    lastMistakeSpoken = rawSpoken
                    lastMistakeAyah = target.ayahNumber
                    isMistakeActive = false
                    tokenMatchedExpectedIdx.add(revealedCount)
                    revealedCount += 1
                    idx += 1
                    continue
                }
            }

            // 7) Isolated genuine mismatch (user stopped or hasn't continued past it):
            //    Hold cursor cleanly so they hear the alert and can immediately correct the word!
            isMistakeActive = true
            mistakeCount += 1
            mistakeEventId += 1
            lastMistakeSpoken = rawSpoken
            lastMistakeAyah = target.ayahNumber
            tokenMatchedExpectedIdx.add(-1)
            idx += 1
        }

        lastTokens = newTokens
        consumedTokenCount = idx
        return getState()
    }

    /**
     * Called immediately when the reciter taps Stop (إنهاء) — flushes any pending trailing spoken word
     * and generates the full Smart Shatibiyyah Post-Stop Evaluation Report showing every recited word,
     * every substituted/skipped error, accuracy %, grade, and verse context.
     */
    fun finalizeStopSessionReport(fullTranscript: String = ""): ProgressiveSessionReport {
        if (fullTranscript.isNotBlank() && !getState().isCompleted) {
            processTranscript(fullTranscript, isPartialStreaming = false)
        }

        val startIdx = sessionStartIndex.coerceIn(0, expectedWords.size)
        val reachedIdx = revealedCount.coerceIn(startIdx, expectedWords.size)

        // Include the remaining words of the currently-in-progress Ayah (if stopped mid-verse)
        // so the reciter sees the full verse and knows exactly where they stopped.
        val displayEndIdx = when {
            expectedWords.isEmpty() -> 0
            reachedIdx >= expectedWords.size -> expectedWords.size
            reachedIdx == startIdx && !isMistakeActive -> {
                // Stopped before revealing any word — show the first Ayah for reference
                val firstAyah = expectedWords[startIdx].ayahNumber
                val firstSurah = expectedWords[startIdx].surahNumber
                var end = startIdx
                while (end < expectedWords.size &&
                    expectedWords[end].surahNumber == firstSurah &&
                    expectedWords[end].ayahNumber == firstAyah
                ) {
                    end++
                }
                end
            }
            else -> {
                val stopWord = expectedWords[reachedIdx]
                // If we stopped right at the start of a brand-new Ayah (not mid-ayah and no active mistake),
                // show cleanly up to the completed Ayah; otherwise finish the in-progress Ayah!
                if (stopWord.wordIndexInAyah == 0 && !isMistakeActive) {
                    reachedIdx
                } else {
                    var end = reachedIdx
                    while (end < expectedWords.size &&
                        expectedWords[end].surahNumber == stopWord.surahNumber &&
                        expectedWords[end].ayahNumber == stopWord.ayahNumber
                    ) {
                        end++
                    }
                    end
                }
            }
        }

        val reviews = mutableListOf<ProgressiveWordReview>()
        val mistakes = mutableListOf<TasmiaMistakeEntry>()
        var correctCnt = 0
        var substitutedCnt = 0
        var skippedCnt = 0
        var hintCnt = 0

        for (i in startIdx until displayEndIdx) {
            val word = expectedWords[i]
            when {
                i < reachedIdx -> {
                    val status = wordStatuses[i] ?: WordTasmiaStatus.CORRECT
                    val spoken = wordMistakeSpoken[i]
                    reviews.add(ProgressiveWordReview(word = word, status = status, spokenWord = spoken))
                    when (status) {
                        WordTasmiaStatus.CORRECT -> correctCnt += 1
                        WordTasmiaStatus.MISTAKE_SUBSTITUTED -> {
                            substitutedCnt += 1
                            mistakes.add(
                                TasmiaMistakeEntry(
                                    wordGlobalIndex = word.globalIndex,
                                    surahNumber = word.surahNumber,
                                    ayahNumber = word.ayahNumber,
                                    expectedUthmani = word.displayUthmani,
                                    spokenWord = spoken,
                                    status = status
                                )
                            )
                        }
                        WordTasmiaStatus.SKIPPED_OMITTED -> {
                            skippedCnt += 1
                            mistakes.add(
                                TasmiaMistakeEntry(
                                    wordGlobalIndex = word.globalIndex,
                                    surahNumber = word.surahNumber,
                                    ayahNumber = word.ayahNumber,
                                    expectedUthmani = word.displayUthmani,
                                    spokenWord = null,
                                    status = status
                                )
                            )
                        }
                        WordTasmiaStatus.NUDGED_HINT -> hintCnt += 1
                        WordTasmiaStatus.HIDDEN -> Unit
                    }
                }
                i == reachedIdx && isMistakeActive && lastMistakeSpoken.isNotBlank() -> {
                    substitutedCnt += 1
                    reviews.add(
                        ProgressiveWordReview(
                            word = word,
                            status = WordTasmiaStatus.MISTAKE_SUBSTITUTED,
                            spokenWord = lastMistakeSpoken
                        )
                    )
                    mistakes.add(
                        TasmiaMistakeEntry(
                            wordGlobalIndex = word.globalIndex,
                            surahNumber = word.surahNumber,
                            ayahNumber = word.ayahNumber,
                            expectedUthmani = word.displayUthmani,
                            spokenWord = lastMistakeSpoken,
                            status = WordTasmiaStatus.MISTAKE_SUBSTITUTED
                        )
                    )
                }
                else -> {
                    reviews.add(ProgressiveWordReview(word = word, status = WordTasmiaStatus.HIDDEN))
                }
            }
        }

        val evaluatedWords = (correctCnt + substitutedCnt + skippedCnt + hintCnt)
        val accuracyPercent = if (evaluatedWords <= 0) {
            0
        } else {
            // Hints count as half-credit; mistakes & skipped words deduct directly
            val weightedCorrect = correctCnt.toFloat() + (hintCnt * 0.5f)
            ((weightedCorrect / evaluatedWords.toFloat()).coerceIn(0f, 1f) * 100f).roundToInt()
        }

        val (gradeAr, gradeEn) = when {
            evaluatedWords == 0 -> "لم تُسجَّل كلمات بعد" to "No Words Recited Yet"
            accuracyPercent >= 96 && mistakes.isEmpty() -> "ممتاز · حفظ متقن" to "Excellent · Mastered"
            accuracyPercent >= 88 -> "جيد جداً" to "Very Good"
            accuracyPercent >= 75 -> "جيد · يحتاج مراجعة يسيرة" to "Good · Minor Review"
            else -> "يحتاج مراجعة وتثبيت" to "Needs Revision"
        }

        val coveredWords = expectedWords.subList(startIdx, reachedIdx.coerceAtLeast(startIdx))
        val firstWord = coveredWords.firstOrNull() ?: expectedWords.getOrNull(startIdx)
        val lastWord = coveredWords.lastOrNull() ?: firstWord
        val surahNum = firstWord?.surahNumber ?: loadedVerses.firstOrNull()?.surahNumber ?: 1
        val fromAyah = firstWord?.ayahNumber ?: 1
        val toAyah = lastWord?.ayahNumber ?: fromAyah

        val summaryAr = buildString {
            append("تم تسميع $evaluatedWords كلمة بنسبة دقة $accuracyPercent%.")
            if (mistakes.isEmpty() && evaluatedWords > 0) {
                append(" ما شاء الله، تلاوة متقنة بلا أخطاء!")
            } else {
                if (substitutedCnt > 0) append(" أخطاء/تبديل: $substitutedCnt.")
                if (skippedCnt > 0) append(" كلمات ساقطة: $skippedCnt.")
                if (hintCnt > 0) append(" تلميحات: $hintCnt.")
            }
        }

        val summaryEn = buildString {
            append("Recited $evaluatedWords words with $accuracyPercent% accuracy.")
            if (mistakes.isEmpty() && evaluatedWords > 0) {
                append(" MashAllah, flawless recitation!")
            } else {
                if (substitutedCnt > 0) append(" Mistakes: $substitutedCnt.")
                if (skippedCnt > 0) append(" Skipped: $skippedCnt.")
                if (hintCnt > 0) append(" Hints: $hintCnt.")
            }
        }

        val tajweedAudit = QuranTajweedAnalyzer.auditSession(
            wordReviews = reviews,
            matchedSpokenByWordIndex = matchedSpokenByWordIndex,
            avgVoiceClarityPercent = averageVoiceClarityPercent()
        )

        return ProgressiveSessionReport(
            scopeTitleAr = currentTitleAr,
            scopeTitleEn = currentTitleEn,
            surahNumber = surahNum,
            fromAyah = fromAyah,
            toAyah = toAyah,
            totalWordsInScope = expectedWords.size,
            reachedWordCount = reachedIdx - startIdx,
            correctCount = correctCnt,
            mistakeCount = substitutedCnt,
            skippedCount = skippedCnt,
            hintCount = hintCnt,
            accuracyPercent = accuracyPercent,
            gradeAr = gradeAr,
            gradeEn = gradeEn,
            summaryAr = summaryAr,
            summaryEn = summaryEn,
            wordReviews = reviews,
            mistakes = mistakes,
            fullSpokenTranscript = fullTranscript.trim(),
            isCompleted = getState().isCompleted,
            tajweedAudit = tajweedAudit
        )
    }

    /**
     * Detects natural Quranic Waqf & Ibtida' overlap:
     * When the reciter pauses mid-ayah and restarts by repeating 1..8 previously revealed words
     * (e.g. "ذلك الكتاب لا ريب" [pause] "لا ريب فيه هدى للمتقين"), returns how many overlapping
     * tokens should be absorbed silently with ZERO mistakes.
     */
    private fun findWaqfOverlapConsumeCount(
        tokens: List<String>,
        startIdx: Int,
        currentRevealed: Int
    ): Int {
        if (currentRevealed <= 0 || startIdx >= tokens.size) return 0
        val spoken = tokens[startIdx]

        // 1) Immediate single-word repeat of the just-revealed word
        if (wordsMatch(spoken, expectedWords[currentRevealed - 1].normalizedToken)) {
            return 1
        }

        // 2) Multi-word Ibtida' restart walking back 2..8 already-revealed words
        val maxBack = minOf(8, currentRevealed)
        for (back in 2..maxBack) {
            val anchorIdx = currentRevealed - back
            if (!wordsMatch(spoken, expectedWords[anchorIdx].normalizedToken)) continue

            // Count how many consecutive tokens walk forward along expectedWords[anchorIdx .. currentRevealed - 1]
            var matchedRun = 1
            while (
                startIdx + matchedRun < tokens.size &&
                anchorIdx + matchedRun < currentRevealed &&
                wordsMatch(tokens[startIdx + matchedRun], expectedWords[anchorIdx + matchedRun].normalizedToken)
            ) {
                matchedRun += 1
            }

            // Confirmed multi-word Ibtida' overlap if >= 2 consecutive words matched,
            // OR it walked cleanly all the way back to `currentRevealed` (ready for the next unrevealed word!)
            val reachedFrontier = anchorIdx + matchedRun == currentRevealed
            if (matchedRun >= 2 || reachedFrontier) {
                return matchedRun
            }
        }
        return 0
    }

    private fun isPotentialWaqfRepeatPrefix(
        tokens: List<String>,
        startIdx: Int,
        currentRevealed: Int
    ): Boolean {
        if (currentRevealed <= 1 || startIdx != tokens.lastIndex) return false
        val spoken = tokens[startIdx]
        val maxBack = minOf(8, currentRevealed)
        for (back in 2..maxBack) {
            if (wordsMatch(spoken, expectedWords[currentRevealed - back].normalizedToken)) {
                return true
            }
        }
        return false
    }

    /**
     * Checks whether `tokens[idx]` actually matches 1..3 words ahead (`expectedWords[currentRevealed + skip]`),
     * strictly gated by continuation confirmation so a random wrong word is NEVER falsely treated as a skip.
     */
    private fun findConfirmedLookaheadSkip(
        tokens: List<String>,
        idx: Int,
        currentRevealed: Int,
        isMistakeCurrentlyActive: Boolean
    ): Int {
        val spoken = tokens[idx]
        val maxSkip = minOf(3, expectedWords.size - 1 - currentRevealed)
        if (maxSkip < 1) return 0

        for (skip in 1..maxSkip) {
            val targetIdx = currentRevealed + skip
            val targetNorm = expectedWords[targetIdx].normalizedToken
            if (!wordsMatch(spoken, targetNorm)) continue

            // Confirmation A: Next spoken token ALSO matches the very next expected word (2-word anchor!)
            val hasNextTokenConfirmation = idx + 1 < tokens.size &&
                targetIdx + 1 < expectedWords.size &&
                (
                    wordsMatch(tokens[idx + 1], expectedWords[targetIdx + 1].normalizedToken) ||
                        matchHurufMuqattaatLength(tokens, idx + 1, expectedWords[targetIdx + 1].normalizedToken) > 0
                    )

            // Confirmation B: Landed cleanly on the final word of the loaded scope (exact/strong match)
            val isExactEndOfScope = skip == 1 &&
                targetIdx == expectedWords.lastIndex &&
                strongMatch(spoken, targetNorm)

            // Confirmation C: User already had an active mistake at `currentRevealed` and skipped past it
            // directly onto `currentRevealed + 1` with a strong match
            val isSkippingPastActiveMistake = skip == 1 &&
                isMistakeCurrentlyActive &&
                strongMatch(spoken, targetNorm)

            if (hasNextTokenConfirmation || isExactEndOfScope || isSkippingPastActiveMistake) {
                return skip
            }
        }
        return 0
    }

    private fun matchHurufMuqattaatLength(
        tokens: List<String>,
        startIdx: Int,
        expectedNorm: String
    ): Int {
        val variants = QuranArabicPhoneticNormalizer.hurufMuqattaatVariants(expectedNorm)
        if (variants.isEmpty()) return 0
        for (variant in variants) {
            if (startIdx + variant.size > tokens.size) continue
            val allMatch = variant.indices.all { i ->
                wordsMatch(tokens[startIdx + i], variant[i])
            }
            if (allMatch) return variant.size
        }
        return 0
    }

    private fun isHurufMuqattaatPrefix(
        tokens: List<String>,
        startIdx: Int,
        expectedNorm: String
    ): Boolean {
        val variants = QuranArabicPhoneticNormalizer.hurufMuqattaatVariants(expectedNorm)
        if (variants.isEmpty()) return false
        val remaining = tokens.size - startIdx
        for (variant in variants) {
            if (remaining in 1 until variant.size) {
                val matchesPrefix = (0 until remaining).all { i ->
                    wordsMatch(tokens[startIdx + i], variant[i])
                }
                if (matchesPrefix) return true
            }
        }
        return false
    }

    /**
     * Tokenizes spoken transcript while retaining each token's original readable Arabic form
     * for clear mistake reporting ("ما قيل: ...").
     */
    private fun tokenizeWithRaw(transcript: String): List<Pair<String, String>> {
        val rawWords = transcript.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val out = mutableListOf<Pair<String, String>>()
        for (rw in rawWords) {
            val norm = QuranArabicPhoneticNormalizer.normalize(rw)
            if (norm.isNotBlank()) {
                for (t in norm.split(' ').filter { it.isNotBlank() }) {
                    out.add(t to rw)
                }
            }
        }
        return out
    }

    private fun strongMatch(spokenNorm: String, expectedNorm: String): Boolean {
        if (spokenNorm == expectedNorm) return true
        return QuranRecitationAssessmentEngine.wordSimilarity(spokenNorm, expectedNorm) >= 0.86f
    }

    private fun wordsMatch(spokenNorm: String, expectedNorm: String): Boolean {
        if (spokenNorm == expectedNorm) return true
        if (spokenNorm.isBlank() || expectedNorm.isBlank()) return false

        // High-frequency Quranic STT equivalences (Uthmani spelling, tanween-alif, and common ASR splits)
        if ((spokenNorm == "الله" && expectedNorm == "لله") ||
            (spokenNorm == "لله" && expectedNorm == "الله") ||
            (spokenNorm == "ملك" && expectedNorm == "مالك") ||
            (spokenNorm == "مالك" && expectedNorm == "ملك") ||
            (spokenNorm == "هدن" && expectedNorm == "هدي") ||
            (spokenNorm == "هدي" && expectedNorm == "هدن") ||
            (spokenNorm == "شي" && expectedNorm == "شيء") ||
            (spokenNorm == "شيء" && expectedNorm == "شي") ||
            (spokenNorm == "شيا" && expectedNorm == "شيء") ||
            (spokenNorm == "ان" && expectedNorm == "إن") ||
            (spokenNorm == "ياايها" && expectedNorm == "يايها") ||
            (spokenNorm == "يايها" && expectedNorm == "ياايها") ||
            (spokenNorm == "صراط" && expectedNorm == "سراط") ||
            (spokenNorm == "الصراط" && expectedNorm == "السراط")
        ) {
            return true
        }

        // Tanween-fath trailing alef tolerance (e.g., "غفور" vs "غفورا" or "حكيم" vs "حكيما" on waqf/wasl)
        if (spokenNorm.length >= 4 && expectedNorm.length >= 4 &&
            (spokenNorm.removeSuffix("ا") == expectedNorm.removeSuffix("ا"))
        ) {
            return true
        }

        val sim = QuranRecitationAssessmentEngine.wordSimilarity(spokenNorm, expectedNorm)
        val threshold = when {
            expectedNorm.length <= 2 -> 0.99f
            expectedNorm.length <= 4 -> 0.76f
            else -> 0.74f
        }
        if (sim >= threshold) return true

        // Quranic phonetic consonant closeness (ص/س/ث, ض/ظ, ذ/ز/د, ط/ت, ق/ك)
        // Guarded by raw similarity >= 0.64 so genuinely wrong words like الكافرين vs العالمين are NEVER accepted!
        if (expectedNorm.length >= 4 && spokenNorm.length >= 4 && sim >= 0.64f) {
            val spokenSkel = phoneticSkeleton(spokenNorm)
            val expectedSkel = phoneticSkeleton(expectedNorm)
            if (spokenSkel == expectedSkel ||
                QuranRecitationAssessmentEngine.wordSimilarity(spokenSkel, expectedSkel) >= 0.89f
            ) {
                return true
            }
        }

        // Optional leading conjunction flexibility when both start with the same prefix (e.g. و/ف)
        val trimmedExpected = expectedNorm.removePrefix("و").removePrefix("ف")
        val trimmedSpoken = spokenNorm.removePrefix("و").removePrefix("ف")
        if (spokenNorm.firstOrNull() == expectedNorm.firstOrNull() &&
            trimmedSpoken.isNotEmpty() &&
            trimmedExpected.isNotEmpty() &&
            QuranRecitationAssessmentEngine.wordSimilarity(trimmedSpoken, trimmedExpected) >= 0.83f
        ) {
            return true
        }

        // Single-character missing 'ال' normalization only for long words >= 6 chars (ASR drops short al- occasionally)
        if (expectedNorm.startsWith("ال") && expectedNorm.length >= 6 &&
            spokenNorm == expectedNorm.removePrefix("ال")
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
                    'ق' -> 'ك'
                    else -> ch
                }
            )
        }
        return sb.toString()
    }
}
