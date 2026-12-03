package com.example.data.quran

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Pixel-exact visual line calibrator specifically for Madinah Mushaf opening Pages 1 & 2
 * (Surah Al-Fatihah and opening of Surah Al-Baqarah).
 *
 * Different editions of `page001.png` / `page002.png` place their 1 Surah banner + 7 calligraphy
 * lines at very different vertical positions (e.g., King Fahd `width_1024` puts lines 1..8 in the
 * upper half with blank paper below, whereas ornate gilded scans place them in a centered inner
 * frame). Scanning the actual decoded bitmap's ink projection locks every line (`2..8`) directly
 * onto the real Arabic calligraphy pixels so highlights NEVER drift onto blank paper!
 */
object OpeningPageBitmapCalibrator {

    internal data class DetectedInkBand(
        val topPx: Int,
        val bottomPx: Int,
        val leftPx: Int,
        val rightPx: Int,
        val avgInkDensity: Float
    ) {
        val heightPx: Int get() = (bottomPx - topPx + 1).coerceAtLeast(1)
        val centerY: Float get() = (topPx + bottomPx) * 0.5f
    }

    /**
     * Verifies whether `layout` aligns with the real Arabic calligraphy ink inside `bitmap`:
     * - For Pages 1 & 2 (special framed layout): if exact SQLite glyph DB already aligns with ink,
     *   keeps it untouched; otherwise locks all 7 opening text lines pixel-accurately onto the
     *   real calligraphy bands AND snaps every mid-line Ayah circle & next first letter to ink gutters.
     * - For Pages 3..604: if not from `EXACT_GLYPH_DB`, calibrates the 15-line vertical bands to
     *   the actual bitmap calligraphy, trims outer line extents (including short final lines),
     *   and snaps all Ayah circles & next first letters cleanly to ink gutters across every page.
     */
    fun calibrateIfNeeded(
        layout: MushafPageLayout,
        bitmap: Bitmap
    ): MushafPageLayout {
        if (!layout.hasVerifiedCoordinates || layout.ayahs.isEmpty()) return layout
        val w = bitmap.width
        val h = bitmap.height
        if (w < 64 || h < 64) return layout

        if (layout.pageNumber == 1 || layout.pageNumber == 2) {
            if (layout.precision == CoordinatePrecision.EXACT_GLYPH_DB &&
                isLayoutAlignedWithBitmapInk(layout, bitmap)
            ) {
                return layout
            }

            val detectedSevenLines = detectSevenOpeningTextLines(bitmap) ?: return layout
            val lineRemapped = remapOpeningLayoutToDetectedLines(
                layout = layout,
                detectedLines = detectedSevenLines,
                bitmapWidth = w,
                bitmapHeight = h
            )
            return refineHorizontalAyahSplitsWithBitmap(
                layout = lineRemapped,
                bitmap = bitmap,
                trimOuterLineExtents = false
            )
        }

        // Standard 15-line pages (3..604): preserve EXACT_GLYPH_DB directly;
        // calibrate vertical line bands + horizontal Ayah/circle boundaries for Tier 2/3 layouts.
        if (layout.precision == CoordinatePrecision.EXACT_GLYPH_DB) {
            return layout
        }
        val verticallyCalibrated = calibrateStandardLinesVertically(layout, bitmap)
        return refineHorizontalAyahSplitsWithBitmap(
            layout = verticallyCalibrated,
            bitmap = bitmap,
            trimOuterLineExtents = true
        )
    }

    /**
     * Checks whether the layout's Ayah boxes actually sit over real dark ink inside `bitmap`.
     * Uses gentle sampling so sparse calligraphy lines (such as `الٓمٓ` or `لِّلْمُتَّقِينَ` in
     * `ayahinfo_1024.db`) are NEVER falsely flagged as unaligned and overwritten!
     */
    internal fun isLayoutAlignedWithBitmapInk(layout: MushafPageLayout, bitmap: Bitmap): Boolean {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 32 || h < 32) return true
        val segments = layout.ayahs.flatMap { it.lineRegions }
        if (segments.isEmpty()) return true

        var coveredCount = 0
        val rowBuf = IntArray(w)
        val minInkRatio = if (layout.precision == CoordinatePrecision.EXACT_GLYPH_DB) 0.005f else 0.015f
        val requiredFraction = if (layout.precision == CoordinatePrecision.EXACT_GLYPH_DB) 0.72f else 0.85f

        for (seg in segments) {
            val topY = (seg.bounds.top * h).toInt().coerceIn(0, h - 1)
            val botY = (seg.bounds.bottom * h).toInt().coerceIn(topY, h - 1)
            val leftX = (seg.bounds.left * w).toInt().coerceIn(0, w - 1)
            val rightX = (seg.bounds.right * w).toInt().coerceIn(leftX, w - 1)
            val stepY = maxOf(1, (botY - topY) / 14)
            val stepX = maxOf(1, (rightX - leftX) / 36)
            var samples = 0
            var ink = 0
            var y = topY
            while (y <= botY) {
                bitmap.getPixels(rowBuf, 0, w, 0, y, w, 1)
                var x = leftX
                while (x <= rightX) {
                    samples++
                    if (isInkPixel(rowBuf[x])) ink++
                    x += stepX
                }
                y += stepY
            }
            if (samples > 0 && ((ink.toFloat() / samples.toFloat()) >= minInkRatio || ink >= 6)) {
                coveredCount++
            }
        }
        return coveredCount.toFloat() / segments.size.toFloat() >= requiredFraction
    }

    /**
     * Scans `bitmap` horizontally and vertically to locate the exact 7 Quran text lines (`lines 2..8`)
     * on Page 1 (Al-Fatihah) or Page 2 (Al-Baqarah 2:1-5).
     */
    internal fun detectSevenOpeningTextLines(bitmap: Bitmap): List<DetectedInkBand>? {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 64 || h < 64) return null

        val yStep = if (h >= 800) 2 else 1
        val sampledRows = (h + yStep - 1) / yStep
        val xStep = maxOf(1, w / 256)

        // Scan central text corridor (24%..76% width) to find vertical line bands cleanly even if
        // an edition has decorative left/right page borders!
        val centerStartX = (w * 0.24f).toInt().coerceIn(0, w - 1)
        val centerEndX = (w * 0.76f).toInt().coerceIn(centerStartX, w - 1)
        val centerSampleSpan = ((centerEndX - centerStartX) / xStep).coerceAtLeast(1)

        val rowCenterInk = IntArray(sampledRows)
        val rowBuf = IntArray(w)

        for (r in 0 until sampledRows) {
            val y = (r * yStep).coerceAtMost(h - 1)
            bitmap.getPixels(rowBuf, 0, w, 0, y, w, 1)
            var ink = 0
            var x = centerStartX
            while (x <= centerEndX) {
                if (isInkPixel(rowBuf[x])) ink++
                x += xStep
            }
            rowCenterInk[r] = ink
        }

        // Build contiguous vertical ink runs from central corridor
        val rawRuns = mutableListOf<IntRange>()
        var runStart = -1
        for (r in 0 until sampledRows) {
            val active = rowCenterInk[r] >= 2
            if (active && runStart < 0) {
                runStart = r
            } else if (!active && runStart >= 0) {
                rawRuns += (runStart * yStep)..((r - 1) * yStep)
                runStart = -1
            }
        }
        if (runStart >= 0) {
            rawRuns += (runStart * yStep)..((sampledRows - 1) * yStep)
        }
        if (rawRuns.isEmpty()) return null

        // Moderate gap (~0.34% H ≈ 5-6px on 1656px) keeps floating tashkeel/stops with their line
        // without bridging the wider inter-line gap between Bismillah and Line 3.
        val diacriticMergeGapPx = maxOf(3, (h * 0.0034f).toInt())
        val mergedRuns = mutableListOf<IntRange>()
        for (run in rawRuns) {
            if (mergedRuns.isEmpty()) {
                mergedRuns += run
            } else {
                val prev = mergedRuns.last()
                if (run.first - prev.last <= diacriticMergeGapPx) {
                    mergedRuns[mergedRuns.lastIndex] = prev.first..run.last
                } else {
                    mergedRuns += run
                }
            }
        }

        // Attach tiny stray diacritic / banner-border specks (< 1.1% H) to nearest major band (< 2.2% H)
        val minMajorHeightPx = maxOf(6, (h * 0.011f).toInt())
        val maxAttachDistPx = maxOf(8, (h * 0.022f).toInt())
        val majorRuns = mutableListOf<IntRange>()
        val tinySpecks = mutableListOf<IntRange>()
        for (run in mergedRuns) {
            if ((run.last - run.first + 1) >= minMajorHeightPx) {
                majorRuns += run
            } else {
                tinySpecks += run
            }
        }
        if (majorRuns.isEmpty()) return null

        for (speck in tinySpecks) {
            var bestIdx = -1
            var bestDist = Int.MAX_VALUE
            for (i in majorRuns.indices) {
                val mr = majorRuns[i]
                val dist = when {
                    speck.last < mr.first -> mr.first - speck.last
                    speck.first > mr.last -> speck.first - mr.last
                    else -> 0
                }
                if (dist < bestDist) {
                    bestDist = dist
                    bestIdx = i
                }
            }
            if (bestIdx >= 0 && bestDist <= maxAttachDistPx) {
                val mr = majorRuns[bestIdx]
                majorRuns[bestIdx] = minOf(mr.first, speck.first)..maxOf(mr.last, speck.last)
            }
        }

        // Filter out tiny isolated footer page numbers at extreme bottom (> 91% height)
        val unfilteredCandidateRuns = majorRuns.filterNot { run ->
            val topRatio = run.first.toFloat() / h.toFloat()
            val heightRatio = (run.last - run.first + 1).toFloat() / h.toFloat()
            topRatio > 0.91f && heightRatio < 0.032f
        }
        if (unfilteredCandidateRuns.isEmpty()) return null

        // Determine safe horizontal corridor before splitting so banner detection & splitting are accurate
        val (safeLeftX, safeRightX) = detectSafeHorizontalCorridor(bitmap, unfilteredCandidateRuns, w, h)

        // Split any merged double-height text line (e.g., Bismillah + Line 3 touching via diacritic)
        // at its lowest-ink horizontal valley in the middle 44% of the band. Skip index 0 if it is
        // a wide Surah header banner so hollow ornate banners are never split in half!
        val sortedHeights = unfilteredCandidateRuns.map { it.last - it.first + 1 }.sorted()
        val medianRunH = sortedHeights[sortedHeights.size / 2].coerceAtLeast(10)
        val firstExtents = scanHorizontalInkExtents(
            bitmap,
            unfilteredCandidateRuns[0].first,
            unfilteredCandidateRuns[0].last,
            safeLeftX,
            safeRightX
        )
        val firstIsWideBanner = (firstExtents.second - firstExtents.first) >= w * 0.62f &&
            unfilteredCandidateRuns.size >= 2

        val candidateRuns = mutableListOf<IntRange>()
        unfilteredCandidateRuns.forEachIndexed { idx, run ->
            val runH = run.last - run.first + 1
            val skipBannerSplit = (idx == 0 && firstIsWideBanner && runH < medianRunH * 2.1f)
            if (!skipBannerSplit && unfilteredCandidateRuns.size in 3..9 && runH >= (medianRunH * 1.58f).toInt() && runH >= 16) {
                val splitStartR = ((run.first + runH * 0.28f).toInt() / yStep).coerceIn(0, rowCenterInk.lastIndex)
                val splitEndR = ((run.first + runH * 0.72f).toInt() / yStep).coerceIn(splitStartR, rowCenterInk.lastIndex)
                var minInkR = splitStartR
                var minInkVal = Int.MAX_VALUE
                for (r in splitStartR..splitEndR) {
                    if (rowCenterInk[r] < minInkVal) {
                        minInkVal = rowCenterInk[r]
                        minInkR = r
                    }
                }
                val splitY = (minInkR * yStep).coerceIn(run.first + 4, run.last - 4)
                candidateRuns += run.first..(splitY - 1)
                candidateRuns += (splitY + 1)..run.last
            } else {
                candidateRuns += run
            }
        }

        val bands = candidateRuns.map { run ->
            measureHorizontalBoundsForRun(
                bitmap = bitmap,
                topY = run.first,
                bottomY = run.last,
                safeLeftX = safeLeftX,
                safeRightX = safeRightX,
                centerSampleSpan = centerSampleSpan,
                rowCenterInk = rowCenterInk,
                yStep = yStep
            )
        }

        // Helper: identify whether bands[0] is the ornate Surah Header Banner (`سورة الفاتحة` / `سورة البقرة`)
        // so it is NEVER mistakenly mapped to Line 2 (Bismillah)!
        fun firstBandIsSurahBanner(): Boolean {
            if (bands.size < 2) return false
            val first = bands[0]
            val second = bands[1]
            val firstW = (first.rightPx - first.leftPx).toFloat()
            val secondW = (second.rightPx - second.leftPx).coerceAtLeast(1).toFloat()
            val tailHeights = bands.drop(1).map { it.heightPx }.sorted()
            val medianTailH = tailHeights[tailHeights.size / 2].toFloat().coerceAtLeast(1f)
            val firstGap = (second.topPx - first.bottomPx).coerceAtLeast(0)
            val tailGaps = (1 until bands.lastIndex).map { (bands[it + 1].topPx - bands[it].bottomPx).coerceAtLeast(0) }.sorted()
            val medianTailGap = if (tailGaps.isNotEmpty()) tailGaps[tailGaps.size / 2].toFloat().coerceAtLeast(1f) else firstGap.toFloat()

            val wideBannerOverBismillah = firstW >= w * 0.62f && firstW >= secondW * 1.24f
            val tallOrDenseBanner = first.heightPx > medianTailH * 1.25f || first.avgInkDensity > 0.35f
            val separatedByHeaderGap = tailGaps.isNotEmpty() && firstGap > medianTailGap * 1.45f && firstW >= w * 0.52f
            return wideBannerOverBismillah || tallOrDenseBanner || separatedByHeaderGap
        }

        // Select the exact 7 text lines (`lines 2..8`):
        // - Standard `width_1024` has 8 bands (1 Surah banner + 7 text lines) -> bands[1..7]
        // - Ornate framed scans have >= 9 bands -> highest-scoring contiguous 7-band window
        // - 7 bands WITH a Surah header banner at index 0 -> exclude banner & valley-split bands[1..6] into 7 lines!
        return when {
            bands.size == 8 -> bands.subList(1, 8)
            bands.size > 8 -> pickBestSevenLineWindow(bands, h)
            bands.size == 7 -> {
                if (firstBandIsSurahBanner()) {
                    subdivideSpanIntoSevenLines(
                        topPx = bands[1].topPx,
                        bottomPx = bands.last().bottomPx,
                        bitmap = bitmap,
                        safeLeftX = safeLeftX,
                        safeRightX = safeRightX,
                        rowCenterInk = rowCenterInk,
                        yStep = yStep
                    )
                } else {
                    bands
                }
            }
            else -> {
                val totalTop = bands.first().topPx
                val totalBottom = bands.last().bottomPx
                val span = (totalBottom - totalTop).coerceAtLeast(14)
                if (span < (h * 0.20f).toInt()) return null
                val textStartPx = if (bands.size >= 2 && (firstBandIsSurahBanner() || bands[0].heightPx <= (span * 0.22f).toInt())) {
                    bands[1].topPx
                } else {
                    totalTop + (span / 8)
                }
                subdivideSpanIntoSevenLines(
                    topPx = textStartPx,
                    bottomPx = totalBottom,
                    bitmap = bitmap,
                    safeLeftX = safeLeftX,
                    safeRightX = safeRightX,
                    rowCenterInk = rowCenterInk,
                    yStep = yStep
                )
            }
        }
    }

    private fun pickBestSevenLineWindow(bands: List<DetectedInkBand>, pageHeight: Int): List<DetectedInkBand> {
        var bestWindow = bands.subList(1, 8)
        var bestScore = Float.NEGATIVE_INFINITY

        for (start in 0..(bands.size - 7)) {
            val window = bands.subList(start, start + 7)
            val totalSpanRatio = (window.last().bottomPx - window.first().topPx).toFloat() / pageHeight.toFloat()
            if (totalSpanRatio < 0.22f || totalSpanRatio > 0.85f) continue

            // 1. Pitch regularity (real Mushaf text lines sit on a strictly regular baseline grid)
            val pitches = FloatArray(6) { i -> (window[i + 1].centerY - window[i].centerY).coerceAtLeast(1f) }
            val avgPitch = pitches.average().toFloat().coerceAtLeast(1f)
            val pitchStd = sqrt(pitches.map { (it - avgPitch) * (it - avgPitch) }.average().toFloat())
            val pitchCv = pitchStd / avgPitch

            // 2. Height consistency (exclude tall decorative borders & thin frame rules)
            val heights = window.map { it.heightPx.toFloat() }
            val avgH = heights.average().toFloat().coerceAtLeast(1f)
            val hStd = sqrt(heights.map { (it - avgH) * (it - avgH) }.average().toFloat())
            val heightCv = hStd / avgH

            // 3. Calligraphy density (Arabic lines have moderate density, not solid 80%+ frame bars)
            val solidFramePenalty = window.count { it.avgInkDensity > 0.72f || it.heightPx > pageHeight * 0.12f } * 1.5f

            // 4. Prefer having a Surah header band directly above the 7 lines
            val headerAboveBonus = if (start >= 1) 0.45f else 0f

            val score = 3.0f - (pitchCv * 3.5f) - (heightCv * 1.6f) - solidFramePenalty + headerAboveBonus
            if (score > bestScore) {
                bestScore = score
                bestWindow = window
            }
        }
        return bestWindow
    }

    /**
     * Valley-guided 7-line subdivision over `[topPx..bottomPx]`: searches near each uniform
     * boundary (`topPx + k * lineH`) for the lowest-ink horizontal gutter so calligraphy ascenders
     * and descenders stay locked inside their true line instead of slicing mid-letter.
     */
    private fun subdivideSpanIntoSevenLines(
        topPx: Int,
        bottomPx: Int,
        bitmap: Bitmap,
        safeLeftX: Int,
        safeRightX: Int,
        rowCenterInk: IntArray,
        yStep: Int
    ): List<DetectedInkBand> {
        val span = (bottomPx - topPx).coerceAtLeast(7)
        val lineH = span / 7f
        val boundaries = IntArray(8)
        boundaries[0] = topPx.coerceIn(0, bitmap.height - 1)
        boundaries[7] = bottomPx.coerceIn(boundaries[0], bitmap.height - 1)

        val searchHalfWindow = (lineH * 0.28f).toInt().coerceAtLeast(2)
        for (k in 1..6) {
            val nominalY = (topPx + k * lineH).toInt()
            val yMin = maxOf(boundaries[k - 1] + 4, nominalY - searchHalfWindow)
            val yMax = minOf(bottomPx - (7 - k) * 4, nominalY + searchHalfWindow).coerceAtLeast(yMin)
            var bestY = nominalY.coerceIn(yMin, yMax)
            var bestInk = Int.MAX_VALUE
            val rMin = (yMin / yStep).coerceIn(0, rowCenterInk.lastIndex)
            val rMax = (yMax / yStep).coerceIn(rMin, rowCenterInk.lastIndex)
            for (r in rMin..rMax) {
                val ink = rowCenterInk[r]
                val candidateY = (r * yStep).coerceIn(yMin, yMax)
                if (ink < bestInk || (ink == bestInk && abs(candidateY - nominalY) < abs(bestY - nominalY))) {
                    bestInk = ink
                    bestY = candidateY
                }
            }
            boundaries[k] = bestY
        }

        return List(7) { idx ->
            val rawTop = boundaries[idx].coerceIn(0, bitmap.height - 1)
            val rawBot = boundaries[idx + 1].coerceIn(rawTop, bitmap.height - 1)
            // Trim blank inter-line gutters at top/bottom of each split slice to actual ink pixels
            var tightTop = rawTop
            while (tightTop < rawBot && rowCenterInk[(tightTop / yStep).coerceIn(0, rowCenterInk.lastIndex)] < 1) {
                tightTop += yStep
            }
            var tightBot = rawBot
            while (tightBot > tightTop && rowCenterInk[(tightBot / yStep).coerceIn(0, rowCenterInk.lastIndex)] < 1) {
                tightBot -= yStep
            }
            val lTop = if (tightBot - tightTop >= 4) tightTop else rawTop
            val lBot = if (tightBot - tightTop >= 4) tightBot else rawBot
            val (lx, rx) = scanHorizontalInkExtents(bitmap, lTop, lBot, safeLeftX, safeRightX)
            DetectedInkBand(lTop, lBot, lx, rx, avgInkDensity = 0.25f)
        }
    }

    /**
     * Checks blank gap rows between detected ink runs to see if continuous decorative side pillars
     * exist near the left/right edges. If so, restricts horizontal measurement strictly inside the
     * clear inner text frame!
     */
    private fun detectSafeHorizontalCorridor(
        bitmap: Bitmap,
        runs: List<IntRange>,
        w: Int,
        h: Int
    ): Pair<Int, Int> {
        val gapRows = mutableListOf<Int>()
        for (i in 0 until runs.lastIndex) {
            val midY = (runs[i].last + runs[i + 1].first) / 2
            if (midY in 0 until h) gapRows += midY
        }
        val defaultLeft = (w * 0.02f).toInt()
        val defaultRight = (w * 0.98f).toInt()
        if (gapRows.size < 3) return defaultLeft to defaultRight

        val rowBuf = IntArray(w)
        val colGapInkHits = IntArray(w)
        for (y in gapRows) {
            bitmap.getPixels(rowBuf, 0, w, 0, y, w, 1)
            for (x in 0 until w) {
                if (isInkPixel(rowBuf[x])) colGapInkHits[x]++
            }
        }
        val pillarThreshold = (gapRows.size * 0.65f).toInt().coerceAtLeast(2)
        val maxSideBorder = (w * 0.22f).toInt()

        var safeLeft = defaultLeft
        for (x in defaultLeft..maxSideBorder) {
            if (colGapInkHits[x] >= pillarThreshold) {
                safeLeft = (x + (w * 0.012f).toInt()).coerceAtMost(maxSideBorder)
            }
        }
        var safeRight = defaultRight
        for (x in defaultRight downTo (w - maxSideBorder)) {
            if (colGapInkHits[x] >= pillarThreshold) {
                safeRight = (x - (w * 0.012f).toInt()).coerceAtLeast(w - maxSideBorder)
            }
        }
        return if (safeRight - safeLeft >= (w * 0.40f).toInt()) {
            safeLeft to safeRight
        } else {
            defaultLeft to defaultRight
        }
    }

    private fun measureHorizontalBoundsForRun(
        bitmap: Bitmap,
        topY: Int,
        bottomY: Int,
        safeLeftX: Int,
        safeRightX: Int,
        centerSampleSpan: Int,
        rowCenterInk: IntArray,
        yStep: Int
    ): DetectedInkBand {
        val (lx, rx) = scanHorizontalInkExtents(bitmap, topY, bottomY, safeLeftX, safeRightX)
        val rStart = (topY / yStep).coerceIn(0, rowCenterInk.lastIndex)
        val rEnd = (bottomY / yStep).coerceIn(rStart, rowCenterInk.lastIndex)
        var sumDensity = 0f
        var count = 0
        for (r in rStart..rEnd) {
            sumDensity += rowCenterInk[r].toFloat() / centerSampleSpan.toFloat()
            count++
        }
        return DetectedInkBand(
            topPx = topY,
            bottomPx = bottomY,
            leftPx = lx,
            rightPx = rx,
            avgInkDensity = if (count > 0) sumDensity / count else 0f
        )
    }

    private fun scanHorizontalInkExtents(
        bitmap: Bitmap,
        topY: Int,
        bottomY: Int,
        safeLeftX: Int,
        safeRightX: Int
    ): Pair<Int, Int> {
        val w = bitmap.width
        val h = bitmap.height
        val y0 = topY.coerceIn(0, h - 1)
        val y1 = bottomY.coerceIn(y0, h - 1)
        val yStep = maxOf(1, (y1 - y0) / 18)
        val rowBuf = IntArray(w)
        var minX = safeRightX
        var maxX = safeLeftX
        var found = false

        var y = y0
        while (y <= y1) {
            bitmap.getPixels(rowBuf, 0, w, 0, y, w, 1)
            for (x in safeLeftX..safeRightX) {
                if (isInkPixel(rowBuf[x])) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    found = true
                }
            }
            y += yStep
        }
        return if (found && maxX > minX + 10) {
            minX to maxX
        } else {
            safeLeftX to safeRightX
        }
    }

    private fun remapOpeningLayoutToDetectedLines(
        layout: MushafPageLayout,
        detectedLines: List<DetectedInkBand>,
        bitmapWidth: Int,
        bitmapHeight: Int
    ): MushafPageLayout {
        if (detectedLines.size != 7) return layout
        val w = bitmapWidth.toFloat()
        val h = bitmapHeight.toFloat()

        val allLineNums = layout.ayahs.flatMap { it.lineRegions }.map { it.lineNumber }
        val minAyahLine = allLineNums.minOrNull() ?: return layout
        // On Page 1 (Al-Fatihah), Ayah 1:1 IS line 0 (Bismillah);
        // On Page 2 (Al-Baqarah), line 0 is the unnumbered Bismillah header, so Ayah 2:1 starts at line 1!
        val baseLineNum = if (layout.pageNumber == 2) minAyahLine - 1 else minAyahLine

        // Compute existing normalized horizontal span `[oldMinX..oldMaxX]` per lineNumber
        // (including both text regions and decorative end-marker rosettes!)
        val oldMinXByLine = mutableMapOf<Int, Float>()
        val oldMaxXByLine = mutableMapOf<Int, Float>()
        for (ayah in layout.ayahs) {
            for (seg in ayah.lineRegions) {
                oldMinXByLine[seg.lineNumber] = minOf(oldMinXByLine[seg.lineNumber] ?: 1f, seg.bounds.left)
                oldMaxXByLine[seg.lineNumber] = maxOf(oldMaxXByLine[seg.lineNumber] ?: 0f, seg.bounds.right)
            }
            val marker = ayah.endMarkerBounds
            val finalLine = ayah.lineRegions.maxOfOrNull { it.lineNumber }
            if (marker != null && finalLine != null) {
                oldMinXByLine[finalLine] = minOf(oldMinXByLine[finalLine] ?: 1f, marker.left)
                oldMaxXByLine[finalLine] = maxOf(oldMaxXByLine[finalLine] ?: 0f, marker.right)
            }
        }

        // Convert each detected pixel band into normalized `[0..1]` rect (strict zero horizontal overshoot)
        val lineRectsNorm = detectedLines.map { band ->
            val padY = (band.heightPx * 0.04f).coerceIn(1f, h * 0.008f)
            NormalizedRect(
                left = (band.leftPx / w).coerceIn(0f, 1f),
                top = ((band.topPx - padY) / h).coerceIn(0f, 1f),
                right = ((band.rightPx + 1f) / w).coerceIn(0f, 1f),
                bottom = ((band.bottomPx + padY) / h).coerceIn(0f, 1f)
            )
        }

        fun remapRect(lineNum: Int, oldRect: NormalizedRect): NormalizedRect {
            val slot = (lineNum - baseLineNum).coerceIn(0, 6)
            val target = lineRectsNorm[slot]
            val oldMinX = oldMinXByLine[lineNum] ?: oldRect.left
            val oldMaxX = oldMaxXByLine[lineNum] ?: oldRect.right
            val oldSpan = (oldMaxX - oldMinX).coerceAtLeast(0.02f)
            val targetSpan = (target.right - target.left).coerceAtLeast(0.02f)
            val relL = ((oldRect.left - oldMinX) / oldSpan).coerceIn(0f, 1f)
            val relR = ((oldRect.right - oldMinX) / oldSpan).coerceIn(relL, 1f)
            return NormalizedRect(
                left = (target.left + relL * targetSpan).coerceIn(0f, 1f),
                top = target.top,
                right = (target.left + relR * targetSpan).coerceIn(0f, 1f),
                bottom = target.bottom
            )
        }

        val remappedAyahs = layout.ayahs.map { ayah ->
            val newLines = ayah.lineRegions.map { seg ->
                seg.copy(bounds = remapRect(seg.lineNumber, seg.bounds))
            }
            val newWords = ayah.words.map { wr ->
                wr.copy(bounds = remapRect(wr.lineNumber, wr.bounds))
            }
            val finalLineNum = ayah.lineRegions.maxOfOrNull { it.lineNumber }
            val newEndMarker = if (ayah.endMarkerBounds != null && finalLineNum != null) {
                remapRect(finalLineNum, ayah.endMarkerBounds)
            } else {
                null
            }
            ayah.copy(
                lineRegions = newLines,
                words = newWords,
                endMarkerBounds = newEndMarker
            )
        }

        return layout.copy(
            imageWidth = bitmapWidth,
            imageHeight = bitmapHeight,
            ayahs = remappedAyahs
        )
    }

    private data class InkColBlob(
        val leftX: Int,
        val rightX: Int,
        val minY: Int,
        val maxY: Int,
        val pixelCount: Int,
        val hasTopInk: Boolean,
        val hasBottomInk: Boolean
    ) {
        val widthPx: Int get() = (rightX - leftX + 1).coerceAtLeast(1)
        val heightPx: Int get() = (maxY - minY + 1).coerceAtLeast(1)
        val centerX: Float get() = (leftX + rightX) * 0.5f
        val centerY: Float get() = (minY + maxY) * 0.5f
        val fillDensity: Float get() = pixelCount.toFloat() / (widthPx * heightPx).toFloat()
    }

    /**
     * Aligns standard 15-line pages (`3..604`) vertically onto the actual calligraphy rows
     * inside `bitmap` when a full multi-line Mushaf page is present:
     * 1) Detects whether the page's outer text block `[inkTop..inkBot]` is shifted relative to
     *    `STANDARD_TOP..STANDARD_BOTTOM` (e.g., ornate framed editions or slight aspect differences),
     * 2) Snaps each occupied line's top/bottom edges cleanly to the inter-line low-ink horizontal
     *    valleys and real glyph pixels so highlights never drift vertically onto adjacent lines.
     */
    internal fun calibrateStandardLinesVertically(
        layout: MushafPageLayout,
        bitmap: Bitmap
    ): MushafPageLayout {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 64 || h < 64 || layout.ayahs.isEmpty()) return layout

        val yStep = if (h >= 800) 2 else 1
        val sampledRows = (h + yStep - 1) / yStep
        val xStep = maxOf(1, w / 240)
        val startX = (w * 0.14f).toInt().coerceIn(0, w - 1)
        val endX = (w * 0.86f).toInt().coerceIn(startX, w - 1)

        val rowInk = IntArray(sampledRows)
        val rowBuf = IntArray(w)
        for (r in 0 until sampledRows) {
            val y = (r * yStep).coerceAtMost(h - 1)
            bitmap.getPixels(rowBuf, 0, w, 0, y, w, 1)
            var ink = 0
            var x = startX
            while (x <= endX) {
                if (isInkPixel(rowBuf[x])) ink++
                x += xStep
            }
            rowInk[r] = ink
        }

        // Build contiguous major vertical ink bands to verify we have a full multi-line page
        val rawRuns = mutableListOf<IntRange>()
        var runStart = -1
        for (r in 0 until sampledRows) {
            val active = rowInk[r] >= 2
            if (active && runStart < 0) {
                runStart = r
            } else if (!active && runStart >= 0) {
                rawRuns += (runStart * yStep)..((r - 1) * yStep)
                runStart = -1
            }
        }
        if (runStart >= 0) {
            rawRuns += (runStart * yStep)..((sampledRows - 1) * yStep)
        }
        if (rawRuns.isEmpty()) return layout

        val mergeGapPx = maxOf(3, (h * 0.004f).toInt())
        val mergedRuns = mutableListOf<IntRange>()
        for (run in rawRuns) {
            if (mergedRuns.isEmpty()) {
                mergedRuns += run
            } else {
                val prev = mergedRuns.last()
                if (run.first - prev.last <= mergeGapPx) {
                    mergedRuns[mergedRuns.lastIndex] = prev.first..run.last
                } else {
                    mergedRuns += run
                }
            }
        }

        val minBandH = maxOf(6, (h * 0.009f).toInt())
        val majorBands = mergedRuns.filter { (it.last - it.first + 1) >= minBandH }
            .filterNot { run ->
                val topR = run.first.toFloat() / h.toFloat()
                val botR = run.last.toFloat() / h.toFloat()
                val hRatio = (run.last - run.first + 1).toFloat() / h.toFloat()
                (topR > 0.965f || botR < 0.015f) && hRatio < 0.025f
            }
        if (majorBands.size < 8) return layout

        val detectedTopPx = majorBands.first().first.toFloat()
        val detectedBotPx = majorBands.last().last.toFloat()
        val detectedSpan = detectedBotPx - detectedTopPx
        if (detectedSpan < h * 0.55f) return layout

        val maxUsedLine = layout.ayahs.flatMap { it.lineRegions }.maxOfOrNull { it.lineNumber } ?: 15
        val totalSlots = maxOf(15, maxUsedLine).coerceIn(1, 15)
        val slotH = (detectedSpan / totalSlots.toFloat()).coerceAtLeast(8f)

        val lineBandsNorm = mutableMapOf<Int, Pair<Float, Float>>()
        val searchHalf = (slotH * 0.24f).toInt().coerceAtLeast(2)

        fun lowestInkYNear(nominalY: Int, minBound: Int, maxBound: Int): Int {
            val lo = maxOf(minBound, nominalY - searchHalf).coerceIn(0, h - 1)
            val hi = minOf(maxBound, nominalY + searchHalf).coerceIn(lo, h - 1)
            val rLo = (lo / yStep).coerceIn(0, rowInk.lastIndex)
            val rHi = (hi / yStep).coerceIn(rLo, rowInk.lastIndex)
            var bestY = nominalY.coerceIn(lo, hi)
            var bestInk = Int.MAX_VALUE
            for (r in rLo..rHi) {
                val ink = rowInk[r]
                val candY = (r * yStep).coerceIn(lo, hi)
                if (ink < bestInk || (ink == bestInk && abs(candY - nominalY) < abs(bestY - nominalY))) {
                    bestInk = ink
                    bestY = candY
                }
            }
            return bestY
        }

        val usedLineNums = layout.ayahs.flatMap { it.lineRegions }.map { it.lineNumber }.distinct().sorted()
        for (lineNum in usedLineNums) {
            val idx = (lineNum - 1).coerceIn(0, totalSlots - 1)
            val nomTop = (detectedTopPx + idx * slotH).toInt()
            val nomBot = (detectedTopPx + (idx + 1) * slotH).toInt()

            val valleyTop = if (idx == 0) {
                nomTop.coerceIn(0, h - 1)
            } else {
                lowestInkYNear(nomTop, maxOf(0, (nomTop - slotH * 0.35f).toInt()), nomBot - 4)
            }
            val valleyBot = if (idx == totalSlots - 1) {
                nomBot.coerceIn(valleyTop, h - 1)
            } else {
                lowestInkYNear(nomBot, maxOf(valleyTop + 4, (nomBot - slotH * 0.35f).toInt()), h - 1)
            }

            // Trim outer white rows inside the valley so each line hugs its real calligraphy
            var tightTop = valleyTop
            while (tightTop < valleyBot && rowInk[(tightTop / yStep).coerceIn(0, rowInk.lastIndex)] < 1) {
                tightTop += yStep
            }
            var tightBot = valleyBot
            while (tightBot > tightTop && rowInk[(tightBot / yStep).coerceIn(0, rowInk.lastIndex)] < 1) {
                tightBot -= yStep
            }
            val padPx = maxOf(1, (slotH * 0.03f).toInt())
            val finalTop: Int
            val finalBot: Int
            if (tightBot - tightTop >= (slotH * 0.32f).toInt()) {
                finalTop = (tightTop - padPx).coerceAtLeast(valleyTop)
                finalBot = (tightBot + padPx).coerceAtMost(valleyBot)
            } else {
                finalTop = nomTop.coerceIn(0, h - 1)
                finalBot = nomBot.coerceIn(finalTop + 4, h - 1)
            }
            lineBandsNorm[lineNum] = (finalTop / h.toFloat()).coerceIn(0f, 1f) to
                ((finalBot + 1).coerceAtMost(h) / h.toFloat()).coerceIn(0f, 1f)
        }

        val updatedAyahs = layout.ayahs.map { ayah ->
            val newLines = ayah.lineRegions.map { seg ->
                val band = lineBandsNorm[seg.lineNumber] ?: return@map seg
                seg.copy(bounds = seg.bounds.copy(top = band.first, bottom = band.second))
            }
            val newWords = ayah.words.map { wr ->
                val band = lineBandsNorm[wr.lineNumber] ?: return@map wr
                wr.copy(bounds = wr.bounds.copy(top = band.first, bottom = band.second))
            }
            val finalLineNum = ayah.lineRegions.maxOfOrNull { it.lineNumber }
            val finalBand = finalLineNum?.let { lineBandsNorm[it] }
            val newMarker = if (ayah.endMarkerBounds != null && finalBand != null) {
                ayah.endMarkerBounds.copy(top = finalBand.first, bottom = finalBand.second)
            } else {
                ayah.endMarkerBounds
            }
            ayah.copy(
                lineRegions = newLines,
                words = newWords,
                endMarkerBounds = newMarker
            )
        }

        return layout.copy(
            imageWidth = w,
            imageHeight = h,
            ayahs = updatedAyahs
        )
    }

    /**
     * Scans each line's real vertical ink profile in `bitmap` to:
     * 1) Optionally trim outer line extents strictly onto real glyph pixels (`trimOuterLineExtents`),
     * 2) Match all decorative Ayah rosette circles `(n)` on the line in strict RTL order using
     *    shape, hollow-ring/arc symmetry, gutter whitespace separation, and wide kashida search,
     * 3) Snap every Ayah's rosette `[leftX..rightX]` and the following Ayah's very first dark ink
     *    pixel (`leftNeighbor.rightX`) immediately across the blank gutter — eliminating extra-letter
     *    overshoot on both start and end of every Ayah across all 604 pages!
     */
    internal fun refineHorizontalAyahSplitsWithBitmap(
        layout: MushafPageLayout,
        bitmap: Bitmap,
        trimOuterLineExtents: Boolean
    ): MushafPageLayout {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 64 || h < 64 || layout.ayahs.isEmpty()) return layout

        val segMap = mutableMapOf<Pair<Int, Int>, MutableList<AyahLineRegion>>()
        val markerMap = mutableMapOf<Pair<Int, Int>, NormalizedRect?>()
        val wordsMap = mutableMapOf<Pair<Int, Int>, MutableList<WordRegion>>()

        for (ayah in layout.ayahs) {
            val key = ayah.surahNumber to ayah.ayahNumber
            segMap[key] = ayah.lineRegions.toMutableList()
            markerMap[key] = ayah.endMarkerBounds
            wordsMap[key] = ayah.words.toMutableList()
        }

        val allLineNums = layout.ayahs.flatMap { it.lineRegions }.map { it.lineNumber }.distinct().sorted()
        val rowBuf = IntArray(w)

        for (lineNum in allLineNums) {
            data class LineSegRef(
                val ayahKey: Pair<Int, Int>,
                val segIndex: Int,
                var bounds: NormalizedRect,
                var marker: NormalizedRect?
            )

            val refs = mutableListOf<LineSegRef>()
            for ((key, segs) in segMap) {
                val maxLineForAyah = segs.maxOfOrNull { it.lineNumber } ?: -1
                segs.forEachIndexed { idx, seg ->
                    if (seg.lineNumber == lineNum) {
                        val m = if (lineNum == maxLineForAyah) markerMap[key] else null
                        refs += LineSegRef(key, idx, seg.bounds, m)
                    }
                }
            }
            if (refs.isEmpty()) continue
            refs.sortByDescending { it.bounds.right } // RTL visual order: index 0 is rightmost Ayah on line

            val lineTopNorm = refs.minOf { r -> minOf(r.bounds.top, r.marker?.top ?: r.bounds.top) }
            val lineBottomNorm = refs.maxOf { r -> maxOf(r.bounds.bottom, r.marker?.bottom ?: r.bounds.bottom) }
            val oldMinXNorm = refs.minOf { r -> minOf(r.bounds.left, r.marker?.left ?: r.bounds.left) }
            val oldMaxXNorm = refs.maxOf { r -> maxOf(r.bounds.right, r.marker?.right ?: r.bounds.right) }

            val topPx = (lineTopNorm * h).toInt().coerceIn(0, h - 1)
            val bottomPx = (lineBottomNorm * h).toInt().coerceIn(topPx, h - 1)
            val lineH = (bottomPx - topPx + 1).coerceAtLeast(1)
            if (lineH < 8) continue

            // Keep 2% inset so first-letter diacritics/hamza stay included while staying inside the line valley
            val insetY = (lineH * 0.02f).toInt().coerceAtMost(lineH / 6)
            val scanY0 = (topPx + insetY).coerceIn(0, h - 1)
            val scanY1 = (bottomPx - insetY).coerceIn(scanY0, h - 1)
            val scanMidY = (scanY0 + scanY1) * 0.5f

            val scanStartX = if (trimOuterLineExtents) (w * 0.025f).toInt().coerceIn(0, w - 1)
            else ((oldMinXNorm * w) - 4f).toInt().coerceIn(0, w - 1)
            val scanEndX = if (trimOuterLineExtents) (w * 0.975f).toInt().coerceIn(scanStartX, w - 1)
            else ((oldMaxXNorm * w) + 4f).toInt().coerceIn(scanStartX, w - 1)

            val colInk = IntArray(w)
            val colMinY = IntArray(w) { Int.MAX_VALUE }
            val colMaxY = IntArray(w) { Int.MIN_VALUE }
            val colTopInk = IntArray(w)
            val colBotInk = IntArray(w)
            val topThirdLimit = scanY0 + ((scanY1 - scanY0 + 1) * 0.36f).toInt()
            val botThirdStart = scanY1 - ((scanY1 - scanY0 + 1) * 0.36f).toInt()
            var totalInk = 0

            for (y in scanY0..scanY1) {
                bitmap.getPixels(rowBuf, 0, w, 0, y, w, 1)
                val inTop = y <= topThirdLimit
                val inBot = y >= botThirdStart
                for (x in scanStartX..scanEndX) {
                    if (isInkPixel(rowBuf[x])) {
                        colInk[x]++
                        totalInk++
                        if (y < colMinY[x]) colMinY[x] = y
                        if (y > colMaxY[x]) colMaxY[x] = y
                        if (inTop) colTopInk[x]++
                        if (inBot) colBotInk[x]++
                    }
                }
            }
            if (totalInk < 14) continue // Empty/placeholder bitmap — keep verified coordinates intact

            var actualLeftPx = scanStartX
            while (actualLeftPx <= scanEndX && colInk[actualLeftPx] == 0) actualLeftPx++
            var actualRightPx = scanEndX
            while (actualRightPx >= actualLeftPx && colInk[actualRightPx] == 0) actualRightPx--
            if (actualRightPx - actualLeftPx < (w * 0.045f).toInt()) continue

            val lineSpanPx = (actualRightPx - actualLeftPx + 1).toFloat()

            // Optional horizontal outer-edge fit onto actual ink extents (for standard pages 3..604)
            if (trimOuterLineExtents) {
                val oldSpan = (oldMaxXNorm - oldMinXNorm).coerceAtLeast(0.02f)
                val targetLeftNorm = actualLeftPx / w.toFloat()
                val targetRightNorm = (actualRightPx + 1).coerceAtMost(w) / w.toFloat()
                val targetSpanNorm = (targetRightNorm - targetLeftNorm).coerceAtLeast(0.02f)

                fun rescaleX(normX: Float): Float {
                    val rel = ((normX - oldMinXNorm) / oldSpan).coerceIn(0f, 1f)
                    return (targetLeftNorm + rel * targetSpanNorm).coerceIn(0f, 1f)
                }

                for (r in refs) {
                    r.bounds = r.bounds.copy(left = rescaleX(r.bounds.left), right = rescaleX(r.bounds.right))
                    r.marker = r.marker?.let { m -> m.copy(left = rescaleX(m.left), right = rescaleX(m.right)) }
                }
            }

            // Build contiguous ink-column blobs left-to-right across the line
            val blobs = mutableListOf<InkColBlob>()
            var bStart = -1
            var bMinY = Int.MAX_VALUE
            var bMaxY = Int.MIN_VALUE
            var bPixels = 0
            var bHasTop = false
            var bHasBot = false
            for (x in actualLeftPx..actualRightPx) {
                if (colInk[x] > 0) {
                    if (bStart < 0) {
                        bStart = x
                        bMinY = colMinY[x]
                        bMaxY = colMaxY[x]
                        bPixels = colInk[x]
                        bHasTop = colTopInk[x] > 0
                        bHasBot = colBotInk[x] > 0
                    } else {
                        if (colMinY[x] < bMinY) bMinY = colMinY[x]
                        if (colMaxY[x] > bMaxY) bMaxY = colMaxY[x]
                        bPixels += colInk[x]
                        if (colTopInk[x] > 0) bHasTop = true
                        if (colBotInk[x] > 0) bHasBot = true
                    }
                } else if (bStart >= 0) {
                    blobs += InkColBlob(bStart, x - 1, bMinY, bMaxY, bPixels, bHasTop, bHasBot)
                    bStart = -1
                }
            }
            if (bStart >= 0) {
                blobs += InkColBlob(bStart, actualRightPx, bMinY, bMaxY, bPixels, bHasTop, bHasBot)
            }
            if (blobs.size < 2) {
                // Persist outer-trimmed bounds if applied
                for (r in refs) {
                    segMap[r.ayahKey]?.set(r.segIndex, AyahLineRegion(r.ayahKey.first, r.ayahKey.second, lineNum, r.bounds))
                    if (r.marker != null) markerMap[r.ayahKey] = r.marker
                }
                continue
            }

            // Save original bounds per ref before mid-line snapping so words scale cleanly
            val origSegByRef = refs.associate { it.ayahKey to it.bounds }

            // Identify all Ayah end markers on this line in RTL order and assign them globally
            // (preserving strict RTL -> L-to-R decreasing blob indices without colliding on short words)
            val markerRefIndices = refs.indices.filter { refs[it].marker != null }
            val matchedBlobByRef = IntArray(refs.size) { -1 }

            if (markerRefIndices.isNotEmpty()) {
                val maxSearchDist = lineSpanPx * 0.42f

                fun rosetteShapePenalty(bIdx: Int): Float? {
                    val b = blobs[bIdx]
                    if (bIdx >= blobs.lastIndex) return null // Need Ayah text ink on right
                    if (b.widthPx < maxOf(6, (lineH * 0.28f).toInt()) || b.widthPx > (lineH * 1.65f).toInt()) return null
                    if (b.heightPx < maxOf(6, (lineH * 0.34f).toInt())) return null
                    val aspect = b.widthPx.toFloat() / b.heightPx.toFloat()
                    if (aspect < 0.52f || aspect > 1.55f) return null

                    val heightRatio = b.heightPx.toFloat() / lineH.toFloat()
                    val sizePenalty = if (heightRatio < 0.46f) lineH * 0.45f else 0f
                    val aspectPenalty = abs(aspect - 0.90f) * lineH * 0.50f
                    val arcPenalty = if (!b.hasTopInk || !b.hasBottomInk) lineH * 0.50f else 0f
                    val centerPenalty = (abs(b.centerY - scanMidY) / lineH.toFloat()) * lineH * 0.35f

                    val rightGutter = (blobs[bIdx + 1].leftX - b.rightX).coerceAtLeast(0)
                    val leftGutter = if (bIdx > 0) (b.leftX - blobs[bIdx - 1].rightX).coerceAtLeast(0) else rightGutter
                    val minGutter = minOf(leftGutter, rightGutter).coerceAtMost((lineH * 0.35f).toInt())
                    val gutterBonus = minGutter * 0.40f
                    val hollowBonus = if (b.fillDensity in 0.14f..0.60f) lineH * 0.28f else 0f

                    return aspectPenalty + sizePenalty + arcPenalty + centerPenalty - gutterBonus - hollowBonus
                }

                val shapePenalties = Array<Float?>(blobs.size) { bIdx -> rosetteShapePenalty(bIdx) }

                // Build candidate lists per marker ref index
                val candidatesPerMarker = markerRefIndices.map { refIdx ->
                    val curr = refs[refIdx]
                    val next = refs.getOrNull(refIdx + 1)
                    val estCenterPx = curr.marker!!.centerX * w
                    val hasNextOnLine = next != null
                    val minXBound = if (hasNextOnLine) actualLeftPx + maxOf(8, (lineSpanPx * 0.04f).toInt()) else actualLeftPx
                    val maxXBound = actualRightPx - maxOf(8, (lineSpanPx * 0.04f).toInt())

                    val cands = mutableListOf<Pair<Int, Float>>()
                    for (bIdx in blobs.indices) {
                        val sPenalty = shapePenalties[bIdx] ?: continue
                        val b = blobs[bIdx]
                        if (hasNextOnLine && bIdx <= 0) continue
                        if (b.centerX < minXBound || b.centerX > maxXBound) continue
                        val dist = abs(b.centerX - estCenterPx)
                        if (dist > maxSearchDist) continue
                        val cost = dist * 0.72f + sPenalty
                        cands += bIdx to cost
                    }
                    cands.sortedBy { it.second }.take(6)
                }

                // Global order-preserving assignment: as refIdx increases (RTL: right -> left),
                // blobIdx MUST strictly decrease (since blobs are ordered left -> right).
                val bestAssignment = IntArray(markerRefIndices.size) { -1 }
                val currAssignment = IntArray(markerRefIndices.size) { -1 }
                var bestTotalCost = Float.MAX_VALUE

                fun solve(pos: Int, maxAllowedBlobIdx: Int, accCost: Float, matchedCount: Int) {
                    if (accCost >= bestTotalCost && matchedCount == markerRefIndices.size) return
                    if (pos == markerRefIndices.size) {
                        // Prefer matching all markers first, then lowest geometric + proximity cost
                        val missingPenalty = (markerRefIndices.size - matchedCount) * (lineSpanPx * 2f)
                        val total = accCost + missingPenalty
                        if (total < bestTotalCost) {
                            bestTotalCost = total
                            currAssignment.copyInto(bestAssignment)
                        }
                        return
                    }
                    var anyTried = false
                    for ((bIdx, cost) in candidatesPerMarker[pos]) {
                        if (bIdx < maxAllowedBlobIdx) {
                            anyTried = true
                            currAssignment[pos] = bIdx
                            solve(pos + 1, bIdx, accCost + cost, matchedCount + 1)
                        }
                    }
                    if (!anyTried) {
                        currAssignment[pos] = -1
                        solve(pos + 1, maxAllowedBlobIdx, accCost, matchedCount)
                    }
                }

                solve(0, blobs.size, 0f, 0)
                for (mPos in markerRefIndices.indices) {
                    matchedBlobByRef[markerRefIndices[mPos]] = bestAssignment[mPos]
                }
            }

            // Snap each matched Ayah end-rosette (n) and next Ayah's very first letter onto exact ink-blob gutters
            for (i in refs.indices) {
                val bIdx = matchedBlobByRef[i]
                if (bIdx < 0) continue
                val curr = refs[i]
                val marker = curr.marker ?: continue
                val next = refs.getOrNull(i + 1)
                val rosette = blobs[bIdx]

                val newMarkerL = rosette.leftX / w.toFloat()
                val newMarkerR = (rosette.rightX + 1).coerceAtMost(w) / w.toFloat()
                val rightNeighbor = blobs.getOrNull(bIdx + 1)
                val leftNeighbor = if (next != null && bIdx > 0) blobs[bIdx - 1] else null

                val newCurrLeft = rightNeighbor?.let { it.leftX / w.toFloat() }
                    ?.coerceAtLeast(newMarkerR)
                    ?.coerceAtMost(curr.bounds.right - 0.005f)
                    ?: newMarkerR.coerceAtMost(curr.bounds.right - 0.005f)

                curr.marker = marker.copy(left = newMarkerL, right = newMarkerR)
                curr.bounds = curr.bounds.copy(left = maxOf(newCurrLeft, newMarkerR))

                if (next != null && leftNeighbor != null) {
                    val firstInkNextR = (leftNeighbor.rightX + 1).coerceAtMost(rosette.leftX) / w.toFloat()
                    if (firstInkNextR > next.bounds.left + 0.005f && firstInkNextR <= newMarkerL) {
                        next.bounds = next.bounds.copy(right = firstInkNextR)
                    }
                }
            }

            // Persist snapped line segments, end markers, and rescale word boxes on this line proportionally
            for (r in refs) {
                segMap[r.ayahKey]?.set(
                    r.segIndex,
                    AyahLineRegion(r.ayahKey.first, r.ayahKey.second, lineNum, r.bounds)
                )
                if (r.marker != null) {
                    markerMap[r.ayahKey] = r.marker
                }
                val prevRect = origSegByRef[r.ayahKey]
                val words = wordsMap[r.ayahKey]
                if (prevRect != null && words != null && prevRect.width > 0.005f) {
                    val newRect = r.bounds
                    for (wIdx in words.indices) {
                        val wr = words[wIdx]
                        if (wr.lineNumber == lineNum) {
                            val relL = ((wr.bounds.left - prevRect.left) / prevRect.width).coerceIn(0f, 1f)
                            val relR = ((wr.bounds.right - prevRect.left) / prevRect.width).coerceIn(relL, 1f)
                            words[wIdx] = wr.copy(
                                bounds = wr.bounds.copy(
                                    left = (newRect.left + relL * newRect.width).coerceIn(0f, 1f),
                                    right = (newRect.left + relR * newRect.width).coerceIn(0f, 1f)
                                )
                            )
                        }
                    }
                }
            }
        }

        val updatedAyahs = layout.ayahs.map { ayah ->
            val key = ayah.surahNumber to ayah.ayahNumber
            ayah.copy(
                lineRegions = segMap[key]?.toList() ?: ayah.lineRegions,
                words = wordsMap[key]?.toList() ?: ayah.words,
                endMarkerBounds = markerMap[key]
            )
        }
        return layout.copy(
            imageWidth = w,
            imageHeight = h,
            ayahs = updatedAyahs
        )
    }

    private fun isInkPixel(px: Int): Boolean {
        val alpha = (px ushr 24) and 0xFF
        if (alpha < 48) return false
        val r = (px ushr 16) and 0xFF
        val g = (px ushr 8) and 0xFF
        val b = px and 0xFF
        val luma = (r * 299 + g * 587 + b * 114) / 1000
        return luma < 175
    }
}
