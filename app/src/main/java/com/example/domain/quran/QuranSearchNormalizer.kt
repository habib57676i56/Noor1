package com.example.domain.quran

/**
 * Normalizes Arabic Quranic text and user search queries by stripping tashkeel/diacritics,
 * Quranic annotation signs, and tatweel, and unifying hamza/alef/ya/ta-marbuta variants.
 * Used across both offline cached/bundled search and live full-Quran search.
 */
object QuranSearchNormalizer {

    private val whitespaceRegex = Regex("\\s+")
    private val arabicScriptRegex = Regex("[\\u0600-\\u06FF]")

    fun containsArabic(text: String): Boolean = arabicScriptRegex.containsMatchIn(text)

    fun normalize(raw: String): String {
        if (raw.isEmpty()) return ""
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            val code = ch.code
            // Skip Arabic harakat, superscript alef, Quranic annotation signs, and tatweel
            if (code in 0x0610..0x061A ||
                code in 0x064B..0x065F ||
                code == 0x0670 ||
                code in 0x06D6..0x06ED ||
                code == 0x0640
            ) continue
            when (ch) {
                'أ', 'إ', 'آ', 'ٱ', 'ٲ', 'ٳ' -> sb.append('ا')
                'ى' -> sb.append('ي')
                'ة' -> sb.append('ه')
                'ؤ' -> sb.append('و')
                'ئ' -> sb.append('ي')
                '،', '؛', '؟', '.', ',', ';', ':', '!', '"', '\'', '«', '»', '(', ')', '﴿', '﴾', '۞' -> sb.append(' ')
                else -> sb.append(ch.lowercaseChar())
            }
        }
        return sb.toString().replace(whitespaceRegex, " ").trim()
    }

    /**
     * Checks whether [haystack] contains [query] after Arabic normalization.
     */
    fun matches(haystack: String, query: String): Boolean {
        val nq = normalize(query)
        if (nq.isEmpty()) return false
        return normalize(haystack).contains(nq)
    }

    /**
     * Maps normalized character positions back to the original string so matched Arabic words
     * can be highlighted even when the displayed Uthmani verse has full tashkeel/diacritics.
     */
    fun findMatchRanges(original: String, query: String): List<IntRange> {
        val nq = normalize(query)
        if (nq.isEmpty() || original.isEmpty()) return emptyList()

        val normChars = StringBuilder(original.length)
        val normToOrigIndex = IntArray(original.length)
        var lastWasSpace = true

        for (i in original.indices) {
            val ch = original[i]
            val code = ch.code
            if (code in 0x0610..0x061A ||
                code in 0x064B..0x065F ||
                code == 0x0670 ||
                code in 0x06D6..0x06ED ||
                code == 0x0640
            ) continue

            val mapped = when (ch) {
                'أ', 'إ', 'آ', 'ٱ', 'ٲ', 'ٳ' -> 'ا'
                'ى' -> 'ي'
                'ة' -> 'ه'
                'ؤ' -> 'و'
                'ئ' -> 'ي'
                '،', '؛', '؟', '.', ',', ';', ':', '!', '"', '\'', '«', '»', '(', ')', '﴿', '﴾', '۞' -> ' '
                else -> ch.lowercaseChar()
            }

            if (mapped.isWhitespace()) {
                if (!lastWasSpace) {
                    normToOrigIndex[normChars.length] = i
                    normChars.append(' ')
                    lastWasSpace = true
                }
            } else {
                normToOrigIndex[normChars.length] = i
                normChars.append(mapped)
                lastWasSpace = false
            }
        }

        val normalized = normChars.toString().trimEnd()
        if (normalized.isEmpty()) return emptyList()

        val ranges = mutableListOf<IntRange>()
        var searchFrom = 0
        while (searchFrom < normalized.length) {
            val idx = normalized.indexOf(nq, startIndex = searchFrom)
            if (idx < 0) break
            val origStart = normToOrigIndex[idx]
            val lastNormIdx = (idx + nq.length - 1).coerceAtMost(normalized.length - 1)
            var origEnd = normToOrigIndex[lastNormIdx]
            // Extend through trailing combining diacritics attached to the matched last letter
            while (origEnd + 1 < original.length) {
                val nextCode = original[origEnd + 1].code
                if (nextCode in 0x0610..0x061A ||
                    nextCode in 0x064B..0x065F ||
                    nextCode == 0x0670 ||
                    nextCode in 0x06D6..0x06ED
                ) {
                    origEnd++
                } else {
                    break
                }
            }
            ranges += origStart..origEnd
            searchFrom = idx + nq.length
        }
        return ranges
    }
}
