package com.example.domain.quran

import android.content.Context
import com.example.data.quran.AyahPageRegion
import com.example.data.quran.MushafCoordinateTransform
import com.example.data.quran.MushafPageLayout
import com.example.data.quran.NormalizedRect
import com.example.data.quran.WordRegion
import com.example.security.NoorCryptoVault
import com.example.security.NoorEncryptedPrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Interactive Hifz & Tasmee modes applied directly over the basic 604-page pictured
 * Madinah Mushaf paper, lines, calligraphy, and exact word coordinates.
 */
enum class MushafBlankMaskMode(
    val key: String,
    val labelAr: String,
    val labelEn: String
) {
    OFF(
        key = "OFF",
        labelAr = "قراءة عادية",
        labelEn = "Normal"
    ),
    OPEN_BLANKS(
        key = "OPEN_BLANKS",
        labelAr = "فراغات مفتوحة",
        labelEn = "Open Blanks"
    ),
    SMART_GAPS(
        key = "SMART_GAPS",
        labelAr = "فراغات ذكية",
        labelEn = "Smart Blanks"
    ),
    HIDE_ALL_WORDS(
        key = "HIDE_ALL_WORDS",
        labelAr = "إخفاء متدرج",
        labelEn = "Hide Page"
    ),
    PROGRESSIVE_WORDS(
        key = "PROGRESSIVE_WORDS",
        labelAr = "كلمة بكلمة",
        labelEn = "Word-by-Word"
    );

    companion object {
        fun fromKey(key: String?): MushafBlankMaskMode =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: OFF
    }
}

enum class MushafWordSlotStatus {
    VISIBLE,
    OPEN_TRACK_SLOT,
    VEILED_BLANK,
    CURSOR_TARGET,
    REVEALED_CORRECT,
    REVEALED_HINT,
    MISTAKE_ALERT
}

/**
 * Single word region mapped onto a Madinah Mushaf page bitmap for pictured-page Hifz tracking,
 * non-blocking open word slots, tap-to-peek, live voice recitation reveal, and mistake feedback.
 */
data class MushafWordSlot(
    val globalIndex: Int,
    val surahNumber: Int,
    val ayahNumber: Int,
    val wordIndexInAyah: Int,
    val displayUthmani: String,
    val bounds: NormalizedRect,
    val status: MushafWordSlotStatus,
    val isTapPeeked: Boolean = false,
    val isNonBlockingMode: Boolean = false
) {
    val isMaskingText: Boolean
        get() = !isNonBlockingMode &&
            (status == MushafWordSlotStatus.VEILED_BLANK || status == MushafWordSlotStatus.CURSOR_TARGET)
}

/**
 * Aligns canonical [ExpectedPageWord] items (and [ProgressiveRecitationState] live statuses)
 * onto exact [MushafPageLayout] glyph/word bounds — or RTL line slices if word glyphs are
 * unavailable offline — while keeping Ayah end-rosette markers (`endMarkerBounds`) and
 * important landmark words/headers uncovered.
 */
object MadinahMushafWordMapper {

    private val DIACRITICS_REGEX = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")

    private val IMPORTANT_LANDMARK_TOKENS = setOf(
        "الله", "لله", "بالله", "تالله", "والله", "فالله",
        "رب", "ربي", "ربنا", "ربكم", "ربهم", "ربه",
        "قل", "بسم", "الرحمن", "الرحيم", "مالك",
        "يايها", "ياأيها", "ان", "إنا", "قلنا"
    )

    private fun stripQuranDiacritics(word: String): String =
        word.replace(DIACRITICS_REGEX, "")
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ٱ', 'ا')
            .replace('ى', 'ي')
            .trim()

    /**
     * Identifies important Quranic structural/sacred anchor words that must NEVER be covered
     * in Smart Gaps mode ("ما تخفي المهم").
     */
    fun isImportantAnchorWord(displayUthmani: String, wordIndexInAyah: Int): Boolean {
        if (wordIndexInAyah <= 0) return true
        if (displayUthmani.contains('۩') || displayUthmani.contains('۞')) return true
        val bare = stripQuranDiacritics(displayUthmani)
        return bare in IMPORTANT_LANDMARK_TOKENS
    }

    /**
     * Deterministic smart-blank selector (~45% secondary words veiled per Ayah) that always keeps
     * word 0 and key landmark words visible as memory anchors.
     */
    fun isSmartGapWord(
        surahNumber: Int,
        ayahNumber: Int,
        wordIndexInAyah: Int,
        totalWordsInAyah: Int,
        displayUthmani: String = ""
    ): Boolean {
        if (totalWordsInAyah <= 1 || wordIndexInAyah <= 0) return false
        if (displayUthmani.isNotBlank() && isImportantAnchorWord(displayUthmani, wordIndexInAyah)) {
            return false
        }
        if (totalWordsInAyah == 2) return wordIndexInAyah == 1
        val phase = (surahNumber + ayahNumber) and 1
        return ((wordIndexInAyah + phase) and 1) == 1
    }

    fun mapPageToWordSlots(
        layout: MushafPageLayout?,
        expectedWords: List<ExpectedPageWord>,
        mode: MushafBlankMaskMode,
        progressiveState: ProgressiveRecitationState,
        peekedWordIndices: Set<Int> = emptySet(),
        isLiveVoiceCursorActive: Boolean = false
    ): List<MushafWordSlot> {
        if (layout == null || !layout.hasVerifiedCoordinates || mode == MushafBlankMaskMode.OFF) {
            return emptyList()
        }

        val isNonBlocking = mode == MushafBlankMaskMode.OPEN_BLANKS
        val expectedByAyah = expectedWords.groupBy { it.surahNumber to it.ayahNumber }
        val result = ArrayList<MushafWordSlot>(expectedWords.size.coerceAtLeast(32))

        for (ayah in layout.ayahs) {
            // Skip decorative Surah title headers (ayahNumber <= 0); Al-Fatihah 1:1 has ayahNumber == 1
            if (ayah.ayahNumber <= 0) continue

            val expList = expectedByAyah[ayah.surahNumber to ayah.ayahNumber].orEmpty()
            if (expList.isNotEmpty()) {
                val wordRects = resolveBoundsForExpectedWords(ayah, expList)
                for (i in expList.indices) {
                    val exp = expList[i]
                    val bounds = wordRects[i]
                    if (bounds.width <= 0.002f || bounds.height <= 0.002f) continue

                    val status = resolveWordStatus(
                        globalIndex = exp.globalIndex,
                        surahNumber = exp.surahNumber,
                        ayahNumber = exp.ayahNumber,
                        wordIndexInAyah = i,
                        totalWordsInAyah = expList.size,
                        displayUthmani = exp.displayUthmani,
                        mode = mode,
                        progressiveState = progressiveState,
                        peekedWordIndices = peekedWordIndices,
                        isLiveVoiceCursorActive = isLiveVoiceCursorActive
                    )

                    result += MushafWordSlot(
                        globalIndex = exp.globalIndex,
                        surahNumber = exp.surahNumber,
                        ayahNumber = exp.ayahNumber,
                        wordIndexInAyah = i,
                        displayUthmani = exp.displayUthmani,
                        bounds = bounds,
                        status = status,
                        isTapPeeked = exp.globalIndex in peekedWordIndices,
                        isNonBlockingMode = isNonBlocking
                    )
                }
            } else {
                // Immediate geometric fallback from ayahinfo DB words or lineRegions while verses load
                val rawBoxes = buildFallbackGeometryForAyah(ayah)
                for (i in rawBoxes.indices) {
                    val (label, box) = rawBoxes[i]
                    if (box.width <= 0.002f || box.height <= 0.002f) continue
                    val syntheticId = -(((ayah.surahNumber * 1000 + ayah.ayahNumber) * 200) + i + 1)
                    val peeked = syntheticId in peekedWordIndices
                    val status = when {
                        peeked -> MushafWordSlotStatus.REVEALED_HINT
                        mode == MushafBlankMaskMode.OPEN_BLANKS -> MushafWordSlotStatus.OPEN_TRACK_SLOT
                        mode == MushafBlankMaskMode.HIDE_ALL_WORDS -> MushafWordSlotStatus.VEILED_BLANK
                        mode == MushafBlankMaskMode.PROGRESSIVE_WORDS -> MushafWordSlotStatus.VEILED_BLANK
                        mode == MushafBlankMaskMode.SMART_GAPS ->
                            if (isSmartGapWord(ayah.surahNumber, ayah.ayahNumber, i, rawBoxes.size, label)) {
                                MushafWordSlotStatus.VEILED_BLANK
                            } else {
                                MushafWordSlotStatus.VISIBLE
                            }
                        else -> MushafWordSlotStatus.VISIBLE
                    }
                    result += MushafWordSlot(
                        globalIndex = syntheticId,
                        surahNumber = ayah.surahNumber,
                        ayahNumber = ayah.ayahNumber,
                        wordIndexInAyah = i,
                        displayUthmani = label,
                        bounds = box,
                        status = status,
                        isTapPeeked = peeked,
                        isNonBlockingMode = isNonBlocking
                    )
                }
            }
        }
        return result
    }

    fun findTappedWordSlot(
        slots: List<MushafWordSlot>,
        normalizedX: Float,
        normalizedY: Float,
        hitPadding: Float = 0.007f
    ): MushafWordSlot? {
        if (slots.isEmpty()) return null
        val exactHits = slots.filter { it.bounds.contains(normalizedX, normalizedY, padding = 0.002f) }
        if (exactHits.isNotEmpty()) {
            return exactHits.minByOrNull { it.bounds.distanceTo(normalizedX, normalizedY) }
        }
        val paddedHits = slots.filter { it.bounds.contains(normalizedX, normalizedY, padding = hitPadding) }
        return paddedHits.minByOrNull { it.bounds.distanceTo(normalizedX, normalizedY) }
    }

    private fun resolveWordStatus(
        globalIndex: Int,
        surahNumber: Int,
        ayahNumber: Int,
        wordIndexInAyah: Int,
        totalWordsInAyah: Int,
        displayUthmani: String,
        mode: MushafBlankMaskMode,
        progressiveState: ProgressiveRecitationState,
        peekedWordIndices: Set<Int>,
        isLiveVoiceCursorActive: Boolean
    ): MushafWordSlotStatus {
        val tracked = progressiveState.wordStatuses[globalIndex]
        when (tracked) {
            WordTasmiaStatus.CORRECT -> return MushafWordSlotStatus.REVEALED_CORRECT
            WordTasmiaStatus.MISTAKE_SUBSTITUTED,
            WordTasmiaStatus.SKIPPED_OMITTED -> return MushafWordSlotStatus.MISTAKE_ALERT
            WordTasmiaStatus.NUDGED_HINT -> return MushafWordSlotStatus.REVEALED_HINT
            else -> Unit
        }

        if (globalIndex in peekedWordIndices) {
            return MushafWordSlotStatus.REVEALED_HINT
        }

        val cursorIdx = progressiveState.revealedCount
        return when (mode) {
            MushafBlankMaskMode.OFF -> MushafWordSlotStatus.VISIBLE
            MushafBlankMaskMode.OPEN_BLANKS -> when {
                globalIndex < cursorIdx -> MushafWordSlotStatus.REVEALED_CORRECT
                globalIndex == cursorIdx -> MushafWordSlotStatus.CURSOR_TARGET
                else -> MushafWordSlotStatus.OPEN_TRACK_SLOT
            }
            MushafBlankMaskMode.PROGRESSIVE_WORDS -> when {
                globalIndex < cursorIdx -> MushafWordSlotStatus.REVEALED_CORRECT
                globalIndex == cursorIdx -> MushafWordSlotStatus.CURSOR_TARGET
                else -> MushafWordSlotStatus.VEILED_BLANK
            }
            MushafBlankMaskMode.HIDE_ALL_WORDS -> when {
                isLiveVoiceCursorActive && globalIndex == cursorIdx -> MushafWordSlotStatus.CURSOR_TARGET
                else -> MushafWordSlotStatus.VEILED_BLANK
            }
            MushafBlankMaskMode.SMART_GAPS -> {
                val isGap = isSmartGapWord(
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber,
                    wordIndexInAyah = wordIndexInAyah,
                    totalWordsInAyah = totalWordsInAyah,
                    displayUthmani = displayUthmani
                )
                when {
                    isLiveVoiceCursorActive && globalIndex == cursorIdx && isGap -> MushafWordSlotStatus.CURSOR_TARGET
                    isGap -> MushafWordSlotStatus.VEILED_BLANK
                    else -> MushafWordSlotStatus.VISIBLE
                }
            }
        }
    }

    private fun resolveBoundsForExpectedWords(
        ayah: AyahPageRegion,
        expList: List<ExpectedPageWord>
    ): List<NormalizedRect> {
        val glyphs = ayah.words.sortedBy { it.wordPosition }
        if (glyphs.isNotEmpty()) {
            val clippedGlyphs = glyphs.mapNotNull { g ->
                MushafCoordinateTransform.clipBoundsExcludingEndMarker(
                    segBounds = g.bounds,
                    endMarkerBounds = ayah.endMarkerBounds
                )?.let { clipped -> g.copy(bounds = clipped) }
            }
            if (clippedGlyphs.isNotEmpty()) {
                return alignExpectedToGlyphs(expList, clippedGlyphs)
            }
        }

        // Offline fallback: proportionally slice Ayah line segments from Right-to-Left
        return sliceLineRegionsRtl(ayah, expList.map { it.displayUthmani.length.coerceAtLeast(1) })
    }

    private fun alignExpectedToGlyphs(
        expList: List<ExpectedPageWord>,
        glyphs: List<WordRegion>
    ): List<NormalizedRect> {
        val n = expList.size
        val m = glyphs.size
        if (n == m) {
            return glyphs.map { it.bounds }
        }
        if (m > n) {
            return List(n) { i ->
                val startG = (i * m) / n
                val endG = (((i + 1) * m) / n - 1).coerceAtLeast(startG)
                val group = glyphs.subList(startG, (endG + 1).coerceAtMost(m))
                val anchorLine = group.first().lineNumber
                val sameLine = group.filter { it.lineNumber == anchorLine }
                mergeRects(sameLine.map { it.bounds })
            }
        }
        val out = ArrayList<NormalizedRect>(n)
        for (i in 0 until n) {
            val gIdx = ((i * m) / n).coerceIn(0, m - 1)
            val sharedIndices = (0 until n).filter { ((it * m) / n).coerceIn(0, m - 1) == gIdx }
            val slotPos = sharedIndices.indexOf(i).coerceAtLeast(0)
            val slotCount = sharedIndices.size.coerceAtLeast(1)
            val parent = glyphs[gIdx].bounds
            if (slotCount == 1) {
                out += parent
            } else {
                val sliceW = parent.width / slotCount.toFloat()
                val right = (parent.right - slotPos * sliceW).coerceAtLeast(parent.left)
                val left = (right - sliceW).coerceAtLeast(parent.left)
                out += NormalizedRect(
                    left = left,
                    top = parent.top,
                    right = right,
                    bottom = parent.bottom
                )
            }
        }
        return out
    }

    private fun mergeRects(rects: List<NormalizedRect>): NormalizedRect {
        if (rects.size == 1) return rects[0]
        var l = 1f
        var t = 1f
        var r = 0f
        var b = 0f
        for (rect in rects) {
            if (rect.left < l) l = rect.left
            if (rect.top < t) t = rect.top
            if (rect.right > r) r = rect.right
            if (rect.bottom > b) b = rect.bottom
        }
        return NormalizedRect(l, t, r, b)
    }

    private fun buildFallbackGeometryForAyah(ayah: AyahPageRegion): List<Pair<String, NormalizedRect>> {
        if (ayah.words.isNotEmpty()) {
            return ayah.words.sortedBy { it.wordPosition }.mapNotNull { w ->
                val clipped = MushafCoordinateTransform.clipBoundsExcludingEndMarker(
                    segBounds = w.bounds,
                    endMarkerBounds = ayah.endMarkerBounds
                ) ?: return@mapNotNull null
                w.textUthmani to clipped
            }
        }
        val syntheticCount = 6
        val slices = sliceLineRegionsRtl(ayah, List(syntheticCount) { 4 })
        return slices.mapIndexed { idx, rect -> "كلمة ${idx + 1}" to rect }
    }

    private fun sliceLineRegionsRtl(
        ayah: AyahPageRegion,
        weights: List<Int>
    ): List<NormalizedRect> {
        val sortedLines = ayah.lineRegions.sortedBy { it.lineNumber }
            .mapNotNull { seg ->
                MushafCoordinateTransform.clipBoundsExcludingEndMarker(
                    segBounds = seg.bounds,
                    endMarkerBounds = ayah.endMarkerBounds
                )?.let { clipped -> seg.copy(bounds = clipped) }
            }
        if (sortedLines.isEmpty() || weights.isEmpty()) {
            return List(weights.size) { ayah.boundingBox }
        }
        val lineWidths = sortedLines.map { it.bounds.width.coerceAtLeast(0.01f) }
        val totalSpan = lineWidths.sum().coerceAtLeast(0.01f)
        val totalWeight = weights.sum().coerceAtLeast(1).toFloat()

        val results = ArrayList<NormalizedRect>(weights.size)
        var consumedWeight = 0f
        for (w in weights) {
            val midFraction = ((consumedWeight + w * 0.5f) / totalWeight).coerceIn(0f, 1f)
            val startFrac = (consumedWeight / totalWeight).coerceIn(0f, 1f)
            val endFrac = ((consumedWeight + w) / totalWeight).coerceIn(startFrac, 1f)
            consumedWeight += w

            val midDist = midFraction * totalSpan
            var acc = 0f
            var chosenIdx = sortedLines.lastIndex
            for (li in sortedLines.indices) {
                val nextAcc = acc + lineWidths[li]
                if (midDist <= nextAcc || li == sortedLines.lastIndex) {
                    chosenIdx = li
                    break
                }
                acc = nextAcc
            }

            val lineStartSpan = acc
            val lineSpan = lineWidths[chosenIdx]
            val segStartDist = (startFrac * totalSpan).coerceIn(lineStartSpan, lineStartSpan + lineSpan)
            val segEndDist = (endFrac * totalSpan).coerceIn(segStartDist + 0.004f, lineStartSpan + lineSpan)

            val localStartFrac = ((segStartDist - lineStartSpan) / lineSpan).coerceIn(0f, 1f)
            val localEndFrac = ((segEndDist - lineStartSpan) / lineSpan).coerceIn(localStartFrac, 1f)

            val bounds = sortedLines[chosenIdx].bounds
            val right = (bounds.right - localStartFrac * bounds.width).coerceIn(bounds.left, bounds.right)
            val left = (bounds.right - localEndFrac * bounds.width).coerceIn(bounds.left, right)
            results += NormalizedRect(
                left = left,
                top = bounds.top,
                right = right,
                bottom = bounds.bottom
            )
        }
        return results
    }
}

/**
 * Authenticated, encrypted record of a Madinah Mushaf page mastered via Pictured-Page Hifz/Tasmee.
 */
data class MushafHifzPageRecord(
    val pageNumber: Int,
    val bestAccuracyPercent: Int,
    val modeKey: String,
    val completedAtMillis: Long,
    val integrityVerified: Boolean = true
)

/**
 * Encrypted, HKDF-HMAC authenticated personal Hifz reminder note pinned to a specific Madani page.
 */
data class MushafHifzPageNote(
    val pageNumber: Int,
    val noteText: String,
    val updatedAtMillis: Long,
    val integrityVerified: Boolean = true
)

/**
 * Cryptographically sealed Tasmee session log (accuracy, speed, duration, mistakes)
 * stored inside AES-256-GCM encrypted prefs and signed with RFC-5869 HKDF HMAC-SHA256.
 */
data class MushafHifzSessionRecord(
    val id: String,
    val scopeTitleAr: String,
    val scopeTitleEn: String,
    val surahNumber: Int,
    val pageNumber: Int,
    val revealedWords: Int,
    val totalWords: Int,
    val mistakeCount: Int,
    val hintCount: Int,
    val durationSeconds: Int,
    val accuracyPercent: Int,
    val modeKey: String,
    val recordedAtMillis: Long,
    val integrityVerified: Boolean = true
)

data class MushafHifzVaultSecuritySummary(
    val totalMasteredPages: Int,
    val totalNotes: Int,
    val totalSessions: Int,
    val verifiedSeals: Int,
    val tamperedSeals: Int
) {
    val allVerified: Boolean get() = tamperedSeals == 0
}

/**
 * AES-256-GCM + RFC-5869 HKDF HMAC-SHA256 tamper-evident vault tracking mastered Madani Mushaf pages,
 * encrypted personal memorization margin notes, and sealed Tasmee session history logs.
 */
object MadinahMushafHifzVault {
    const val PREF_FILE = "noor_mushaf_hifz_vault"
    private const val KEY_RECORDS_JSON = "mastered_pages_json_v1"
    private const val KEY_NOTES_JSON = "mushaf_page_notes_json_v1"
    private const val KEY_SESSIONS_JSON = "mushaf_hifz_sessions_json_v1"
    private const val HMAC_DOMAIN = "mushaf_hifz_mastery_v1"
    private const val HMAC_NOTE_DOMAIN = "mushaf_hifz_note_v1"
    private const val HMAC_SESSION_DOMAIN = "mushaf_hifz_session_v1"

    private val _masteredVersion = MutableStateFlow(0)
    val masteredVersion: StateFlow<Int> = _masteredVersion.asStateFlow()

    fun computeIntegrityMac(
        pageNumber: Int,
        bestAccuracyPercent: Int,
        modeKey: String,
        completedAtMillis: Long
    ): String {
        val payload = "p=$pageNumber|acc=$bestAccuracyPercent|m=$modeKey|t=$completedAtMillis"
        return NoorCryptoVault.computeDomainHmac(HMAC_DOMAIN, payload)
    }

    fun computeNoteIntegrityMac(
        pageNumber: Int,
        noteText: String,
        updatedAtMillis: Long
    ): String {
        val payload = "np=$pageNumber|txt=$noteText|t=$updatedAtMillis"
        return NoorCryptoVault.computeDomainHmac(HMAC_NOTE_DOMAIN, payload)
    }

    fun computeSessionIntegrityMac(
        id: String,
        surahNumber: Int,
        pageNumber: Int,
        revealedWords: Int,
        totalWords: Int,
        mistakeCount: Int,
        hintCount: Int,
        durationSeconds: Int,
        accuracyPercent: Int,
        modeKey: String,
        recordedAtMillis: Long
    ): String {
        val payload = "sid=$id|s=$surahNumber|p=$pageNumber|rw=$revealedWords|tw=$totalWords|" +
            "mk=$mistakeCount|ht=$hintCount|dur=$durationSeconds|acc=$accuracyPercent|m=$modeKey|t=$recordedAtMillis"
        return NoorCryptoVault.computeDomainHmac(HMAC_SESSION_DOMAIN, payload)
    }

    @Synchronized
    fun recordPageMastery(
        context: Context,
        pageNumber: Int,
        accuracyPercent: Int,
        modeKey: String,
        completedAtMillis: Long = System.currentTimeMillis()
    ): MushafHifzPageRecord {
        val clampedPage = pageNumber.coerceIn(1, 604)
        val clampedAcc = accuracyPercent.coerceIn(0, 100)
        val existingMap = loadAllMasteredPages(context)
            .filterValues { it.integrityVerified }
            .toMutableMap()
        val prev = existingMap[clampedPage]
        val finalAcc = if (prev != null) {
            maxOf(prev.bestAccuracyPercent, clampedAcc)
        } else {
            clampedAcc
        }
        val finalMode = if (prev != null && prev.bestAccuracyPercent > clampedAcc) {
            prev.modeKey
        } else {
            modeKey
        }
        val updated = MushafHifzPageRecord(
            pageNumber = clampedPage,
            bestAccuracyPercent = finalAcc,
            modeKey = finalMode,
            completedAtMillis = completedAtMillis,
            integrityVerified = true
        )
        existingMap[clampedPage] = updated
        persistMap(context, existingMap)
        _masteredVersion.value += 1
        return updated
    }

    @Synchronized
    fun loadAllMasteredPages(context: Context): Map<Int, MushafHifzPageRecord> {
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        val raw = prefs.getString(KEY_RECORDS_JSON, "")?.trim().orEmpty()
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val arr = JSONArray(raw)
            val map = LinkedHashMap<Int, MushafHifzPageRecord>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val page = obj.optInt("p", 0)
                if (page !in 1..604) continue
                val acc = obj.optInt("acc", 0).coerceIn(0, 100)
                val modeKey = obj.optString("m", "PROGRESSIVE_WORDS")
                val ts = obj.optLong("t", 0L)
                val storedMac = obj.optString("mac", "")
                val expectedMac = computeIntegrityMac(page, acc, modeKey, ts)
                val valid = storedMac.isNotBlank() &&
                    storedMac.equals(expectedMac, ignoreCase = true)
                map[page] = MushafHifzPageRecord(
                    pageNumber = page,
                    bestAccuracyPercent = acc,
                    modeKey = modeKey,
                    completedAtMillis = ts,
                    integrityVerified = valid
                )
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun getPageRecord(context: Context, pageNumber: Int): MushafHifzPageRecord? =
        loadAllMasteredPages(context)[pageNumber.coerceIn(1, 604)]

    fun getMasteredPageCount(context: Context): Int =
        loadAllMasteredPages(context).values.count { it.integrityVerified && it.bestAccuracyPercent >= 70 }

    @Synchronized
    fun savePageNote(
        context: Context,
        pageNumber: Int,
        noteText: String,
        updatedAtMillis: Long = System.currentTimeMillis()
    ): MushafHifzPageNote? {
        val clampedPage = pageNumber.coerceIn(1, 604)
        val cleaned = noteText.trim()
        val notes = loadAllPageNotes(context)
            .filterValues { it.integrityVerified }
            .toMutableMap()
        if (cleaned.isBlank()) {
            notes.remove(clampedPage)
            persistNotesMap(context, notes)
            _masteredVersion.value += 1
            return null
        }
        val entry = MushafHifzPageNote(
            pageNumber = clampedPage,
            noteText = cleaned,
            updatedAtMillis = updatedAtMillis,
            integrityVerified = true
        )
        notes[clampedPage] = entry
        persistNotesMap(context, notes)
        _masteredVersion.value += 1
        return entry
    }

    @Synchronized
    fun loadAllPageNotes(context: Context): Map<Int, MushafHifzPageNote> {
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        val raw = prefs.getString(KEY_NOTES_JSON, "")?.trim().orEmpty()
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val arr = JSONArray(raw)
            val map = LinkedHashMap<Int, MushafHifzPageNote>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val page = obj.optInt("p", 0)
                if (page !in 1..604) continue
                val txt = obj.optString("txt", "")
                val ts = obj.optLong("t", 0L)
                val storedMac = obj.optString("mac", "")
                val expectedMac = computeNoteIntegrityMac(page, txt, ts)
                val valid = storedMac.isNotBlank() &&
                    storedMac.equals(expectedMac, ignoreCase = true)
                map[page] = MushafHifzPageNote(
                    pageNumber = page,
                    noteText = txt,
                    updatedAtMillis = ts,
                    integrityVerified = valid
                )
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun getPageNote(context: Context, pageNumber: Int): MushafHifzPageNote? =
        loadAllPageNotes(context)[pageNumber.coerceIn(1, 604)]

    @Synchronized
    fun recordTasmeeSession(
        context: Context,
        scopeTitleAr: String,
        scopeTitleEn: String,
        surahNumber: Int,
        pageNumber: Int,
        revealedWords: Int,
        totalWords: Int,
        mistakeCount: Int,
        hintCount: Int,
        durationSeconds: Int,
        accuracyPercent: Int,
        modeKey: String,
        recordedAtMillis: Long = System.currentTimeMillis()
    ): MushafHifzSessionRecord {
        val existing = loadAllSessionRecords(context)
            .filter { it.integrityVerified }
            .toMutableList()
        val rec = MushafHifzSessionRecord(
            id = "sess_${recordedAtMillis}_${surahNumber}_${pageNumber}",
            scopeTitleAr = scopeTitleAr.ifBlank { "سورة $surahNumber" },
            scopeTitleEn = scopeTitleEn.ifBlank { "Surah $surahNumber" },
            surahNumber = surahNumber.coerceIn(1, 114),
            pageNumber = pageNumber.coerceIn(1, 604),
            revealedWords = revealedWords.coerceAtLeast(0),
            totalWords = totalWords.coerceAtLeast(1),
            mistakeCount = mistakeCount.coerceAtLeast(0),
            hintCount = hintCount.coerceAtLeast(0),
            durationSeconds = durationSeconds.coerceAtLeast(0),
            accuracyPercent = accuracyPercent.coerceIn(0, 100),
            modeKey = modeKey.ifBlank { "SHATIBIYYAH_TEXT" },
            recordedAtMillis = recordedAtMillis,
            integrityVerified = true
        )
        existing.add(0, rec)
        persistSessions(context, existing.take(60))
        _masteredVersion.value += 1
        return rec
    }

    @Synchronized
    fun loadAllSessionRecords(context: Context): List<MushafHifzSessionRecord> {
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        val raw = prefs.getString(KEY_SESSIONS_JSON, "")?.trim().orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val list = ArrayList<MushafHifzSessionRecord>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "")
                if (id.isBlank()) continue
                val titleAr = obj.optString("tar", "")
                val titleEn = obj.optString("ten", "")
                val sNum = obj.optInt("s", 1).coerceIn(1, 114)
                val pNum = obj.optInt("p", 1).coerceIn(1, 604)
                val rw = obj.optInt("rw", 0)
                val tw = obj.optInt("tw", 1)
                val mk = obj.optInt("mk", 0)
                val ht = obj.optInt("ht", 0)
                val dur = obj.optInt("dur", 0)
                val acc = obj.optInt("acc", 0).coerceIn(0, 100)
                val modeKey = obj.optString("m", "SHATIBIYYAH_TEXT")
                val ts = obj.optLong("t", 0L)
                val storedMac = obj.optString("mac", "")
                val expectedMac = computeSessionIntegrityMac(
                    id = id,
                    surahNumber = sNum,
                    pageNumber = pNum,
                    revealedWords = rw,
                    totalWords = tw,
                    mistakeCount = mk,
                    hintCount = ht,
                    durationSeconds = dur,
                    accuracyPercent = acc,
                    modeKey = modeKey,
                    recordedAtMillis = ts
                )
                val valid = storedMac.isNotBlank() && storedMac.equals(expectedMac, ignoreCase = true)
                list += MushafHifzSessionRecord(
                    id = id,
                    scopeTitleAr = titleAr,
                    scopeTitleEn = titleEn,
                    surahNumber = sNum,
                    pageNumber = pNum,
                    revealedWords = rw,
                    totalWords = tw,
                    mistakeCount = mk,
                    hintCount = ht,
                    durationSeconds = dur,
                    accuracyPercent = acc,
                    modeKey = modeKey,
                    recordedAtMillis = ts,
                    integrityVerified = valid
                )
            }
            list
        }.getOrDefault(emptyList())
    }

    fun getVaultSecuritySummary(context: Context): MushafHifzVaultSecuritySummary {
        val pages = loadAllMasteredPages(context).values
        val notes = loadAllPageNotes(context).values
        val sessions = loadAllSessionRecords(context)
        val verified = pages.count { it.integrityVerified } +
            notes.count { it.integrityVerified } +
            sessions.count { it.integrityVerified }
        val tampered = pages.count { !it.integrityVerified } +
            notes.count { !it.integrityVerified } +
            sessions.count { !it.integrityVerified }
        return MushafHifzVaultSecuritySummary(
            totalMasteredPages = pages.count { it.integrityVerified },
            totalNotes = notes.count { it.integrityVerified },
            totalSessions = sessions.count { it.integrityVerified },
            verifiedSeals = verified,
            tamperedSeals = tampered
        )
    }

    @Synchronized
    fun clearAll(context: Context) {
        NoorEncryptedPrefs.open(context, PREF_FILE).clear()
        _masteredVersion.value += 1
    }

    private fun persistMap(context: Context, map: Map<Int, MushafHifzPageRecord>) {
        val arr = JSONArray()
        map.values.sortedBy { it.pageNumber }.forEach { rec ->
            val mac = computeIntegrityMac(
                pageNumber = rec.pageNumber,
                bestAccuracyPercent = rec.bestAccuracyPercent,
                modeKey = rec.modeKey,
                completedAtMillis = rec.completedAtMillis
            )
            arr.put(
                JSONObject().apply {
                    put("p", rec.pageNumber)
                    put("acc", rec.bestAccuracyPercent)
                    put("m", rec.modeKey)
                    put("t", rec.completedAtMillis)
                    put("mac", mac)
                }
            )
        }
        NoorEncryptedPrefs.open(context, PREF_FILE).putString(KEY_RECORDS_JSON, arr.toString())
    }

    private fun persistNotesMap(context: Context, map: Map<Int, MushafHifzPageNote>) {
        val arr = JSONArray()
        map.values.sortedBy { it.pageNumber }.forEach { note ->
            val mac = computeNoteIntegrityMac(
                pageNumber = note.pageNumber,
                noteText = note.noteText,
                updatedAtMillis = note.updatedAtMillis
            )
            arr.put(
                JSONObject().apply {
                    put("p", note.pageNumber)
                    put("txt", note.noteText)
                    put("t", note.updatedAtMillis)
                    put("mac", mac)
                }
            )
        }
        NoorEncryptedPrefs.open(context, PREF_FILE).putString(KEY_NOTES_JSON, arr.toString())
    }

    private fun persistSessions(context: Context, sessions: List<MushafHifzSessionRecord>) {
        val arr = JSONArray()
        sessions.forEach { s ->
            val mac = computeSessionIntegrityMac(
                id = s.id,
                surahNumber = s.surahNumber,
                pageNumber = s.pageNumber,
                revealedWords = s.revealedWords,
                totalWords = s.totalWords,
                mistakeCount = s.mistakeCount,
                hintCount = s.hintCount,
                durationSeconds = s.durationSeconds,
                accuracyPercent = s.accuracyPercent,
                modeKey = s.modeKey,
                recordedAtMillis = s.recordedAtMillis
            )
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("tar", s.scopeTitleAr)
                    put("ten", s.scopeTitleEn)
                    put("s", s.surahNumber)
                    put("p", s.pageNumber)
                    put("rw", s.revealedWords)
                    put("tw", s.totalWords)
                    put("mk", s.mistakeCount)
                    put("ht", s.hintCount)
                    put("dur", s.durationSeconds)
                    put("acc", s.accuracyPercent)
                    put("m", s.modeKey)
                    put("t", s.recordedAtMillis)
                    put("mac", mac)
                }
            )
        }
        NoorEncryptedPrefs.open(context, PREF_FILE).putString(KEY_SESSIONS_JSON, arr.toString())
    }
}
