package app.mypass

import android.graphics.Bitmap
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class BarcodeVector(
    val runs: List<Int>,
    val quietZone: Int = DEFAULT_QUIET_ZONE,
    val height: Int = DEFAULT_HEIGHT,
    val verified: Boolean = false,
) {
    fun toJson(): JSONObject {
        return JSONObject()
            .put("runs", JSONArray(runs))
            .put("quietZone", quietZone)
            .put("height", height)
            .put("verified", verified)
    }

    companion object {
        const val MAX_RUNS = 2000
        const val MAX_MODULES = 4096
        const val DEFAULT_QUIET_ZONE = 10
        const val DEFAULT_HEIGHT = 16

        fun normalize(
            runs: List<Int>,
            quietZone: Int? = null,
            height: Int? = null,
            verified: Boolean = false,
        ): BarcodeVector? {
            if (runs.size < 3 || runs.size > MAX_RUNS) {
                return null
            }

            var total = 0L
            for (run in runs) {
                if (run <= 0) {
                    return null
                }
                total += run
                if (total > MAX_MODULES) {
                    return null
                }
            }
            if (total <= 0L) {
                return null
            }

            return BarcodeVector(
                runs = runs.toList(),
                quietZone = (quietZone ?: DEFAULT_QUIET_ZONE).coerceIn(0, 64),
                height = (height ?: DEFAULT_HEIGHT).coerceIn(6, 160),
                verified = verified,
            )
        }

        fun fromJson(json: JSONObject?): BarcodeVector? {
            if (json == null) {
                return null
            }
            val array = json.optJSONArray("runs") ?: return null
            if (array.length() < 3 || array.length() > MAX_RUNS) {
                return null
            }
            val runs = ArrayList<Int>(array.length())
            for (index in 0 until array.length()) {
                val value = array.optInt(index, Int.MIN_VALUE)
                if (value <= 0) {
                    return null
                }
                runs.add(value)
            }
            return normalize(
                runs = runs,
                quietZone = json.optInt("quietZone", DEFAULT_QUIET_ZONE),
                height = json.optInt("height", DEFAULT_HEIGHT),
                verified = json.optBoolean("verified", false),
            )
        }
    }
}

internal object BarcodeTracer {
    private data class Band(
        val start: Int,
        val end: Int,
        val length: Int,
        val score: Double,
    )

    private data class Extent(
        val start: Int,
        val end: Int,
        val length: Int,
        val score: Double,
    )

    private data class WindowPeak(
        val start: Int,
        val end: Int,
        val value: Double,
        val center: Double,
    )

    private data class ModuleEstimate(
        val moduleWidth: Double,
        val error: Double,
        val totalModules: Int,
        val quantized: List<Int>,
    )

    private data class Candidate(
        val vector: BarcodeVector,
        val axisX: Boolean,
        val quality: Double,
        val signature: String,
    )

    fun trace(bitmap: Bitmap): BarcodeVector? = traceCandidates(bitmap).firstOrNull()

    fun traceCandidates(bitmap: Bitmap): List<BarcodeVector> {
        if (bitmap.width <= 0 || bitmap.height <= 0) {
            return emptyList()
        }

        val maxEdge = 1600
        val longest = max(bitmap.width, bitmap.height)
        val scaled = if (longest > maxEdge) {
            val factor = maxEdge.toFloat() / longest
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * factor).toInt().coerceAtLeast(1),
                (bitmap.height * factor).toInt().coerceAtLeast(1),
                true,
            )
        } else {
            bitmap
        }

        return try {
            val width = scaled.width
            val height = scaled.height
            val pixels = IntArray(width * height)
            scaled.getPixels(pixels, 0, width, 0, 0, width, height)
            traceCandidates(pixels, width, height)
        } finally {
            if (scaled !== bitmap) {
                scaled.recycle()
            }
        }
    }

    fun trace(pixels: IntArray, width: Int, height: Int): BarcodeVector? =
        traceCandidates(pixels, width, height).firstOrNull()

    fun traceCandidates(
        pixels: IntArray,
        width: Int,
        height: Int,
        maxCandidates: Int = 12,
    ): List<BarcodeVector> {
        if (width < 16 || height < 16 || pixels.size < width * height) {
            return emptyList()
        }
        if (width.toLong() * height.toLong() > 6_000_000L) {
            return emptyList()
        }

        val gray = IntArray(width * height)
        for (index in gray.indices) {
            val color = pixels[index]
            val red = (color shr 16) and 0xFF
            val green = (color shr 8) and 0xFF
            val blue = color and 0xFF
            gray[index] = ((red * 299 + green * 587 + blue * 114) / 1000)
        }

        val otsu = otsuThreshold(gray)
        val thresholds = linkedSetOf(otsu, min(250, otsu + 36))
        val binaries = ArrayList<ByteArray>()
        binaries.add(binarizeAdaptive(gray, width, height))
        for (threshold in thresholds) {
            binaries.add(binarizeGlobal(gray, width, height, threshold))
        }

        val minBand = max(8, floor(min(width, height) * 0.015).toInt())
        val candidates = ArrayList<Candidate>()
        for (binary in binaries) {
            val rowsProfile = transitionProfile(binary, width, height, axisX = true)
            val colsProfile = transitionProfile(binary, width, height, axisX = false)
            val axes = listOf(
                Triple(true, rowsProfile, width),
                Triple(false, colsProfile, height),
            )

            for ((axisX, profile, readSize) in axes) {
                val bands = findCandidateBands(profile, minBand)
                val minExtent = max(24, floor(readSize * 0.08).toInt())
                for (band in bands) {
                    val extents = findExtents(
                        binary,
                        width,
                        height,
                        axisX,
                        band.start,
                        band.end,
                        minExtent,
                    ).take(2)
                    for (extent in extents) {
                        val candidate = evaluateCandidate(
                            binary,
                            width,
                            height,
                            axisX,
                            band,
                            extent,
                            minExtent,
                            minBand,
                        )
                        if (candidate != null) {
                            candidates.add(candidate)
                        }
                    }
                }
            }
        }

        candidates.sortBy { it.quality }
        val unique = ArrayList<BarcodeVector>()
        val seen = HashSet<String>()
        val limit = max(1, maxCandidates)
        for (candidate in candidates) {
            if (!seen.add(candidate.signature)) {
                continue
            }
            unique.add(candidate.vector)
            if (unique.size >= limit) {
                break
            }
        }
        return unique
    }

    private fun otsuThreshold(gray: IntArray): Int {
        val histogram = IntArray(256)
        for (value in gray) {
            histogram[value.coerceIn(0, 255)] += 1
        }
        var totalSum = 0.0
        for (value in 0 until 256) {
            totalSum += value.toDouble() * histogram[value]
        }

        val total = gray.size
        var backgroundWeight = 0
        var backgroundSum = 0.0
        var bestVariance = -1.0
        var threshold = 127
        for (value in 0 until 256) {
            backgroundWeight += histogram[value]
            if (backgroundWeight == 0) {
                continue
            }
            val foregroundWeight = total - backgroundWeight
            if (foregroundWeight == 0) {
                break
            }
            backgroundSum += value.toDouble() * histogram[value]
            val backgroundMean = backgroundSum / backgroundWeight
            val foregroundMean = (totalSum - backgroundSum) / foregroundWeight
            val delta = backgroundMean - foregroundMean
            val variance = backgroundWeight.toDouble() * foregroundWeight * delta * delta
            if (variance > bestVariance) {
                bestVariance = variance
                threshold = value
            }
        }
        return threshold
    }

    private fun binarizeAdaptive(gray: IntArray, width: Int, height: Int): ByteArray {
        val stride = width + 1
        val integral = IntArray(stride * (height + 1))
        for (y in 0 until height) {
            var rowSum = 0
            for (x in 0 until width) {
                rowSum += gray[y * width + x]
                integral[(y + 1) * stride + x + 1] = integral[y * stride + x + 1] + rowSum
            }
        }

        val radius = max(12, min(80, min(width, height) / 8))
        val binary = ByteArray(width * height)
        for (y in 0 until height) {
            val top = max(0, y - radius)
            val bottom = min(height - 1, y + radius)
            for (x in 0 until width) {
                val left = max(0, x - radius)
                val right = min(width - 1, x + radius)
                val count = (right - left + 1) * (bottom - top + 1)
                val sum = integral[(bottom + 1) * stride + right + 1] -
                    integral[top * stride + right + 1] -
                    integral[(bottom + 1) * stride + left] +
                    integral[top * stride + left]
                val mean = sum.toDouble() / count
                val value = gray[y * width + x]
                binary[y * width + x] = if (value < mean - 10.0) 1 else 0
            }
        }
        return binary
    }

    private fun binarizeGlobal(gray: IntArray, width: Int, height: Int, threshold: Int): ByteArray {
        val binary = ByteArray(width * height)
        for (index in 0 until width * height) {
            binary[index] = if (gray[index] <= threshold) 1 else 0
        }
        return binary
    }

    private fun transitionProfile(binary: ByteArray, width: Int, height: Int, axisX: Boolean): IntArray {
        if (axisX) {
            val profile = IntArray(height)
            for (y in 0 until height) {
                val offset = y * width
                var count = 0
                for (x in 1 until width) {
                    if (binary[offset + x] != binary[offset + x - 1]) {
                        count += 1
                    }
                }
                profile[y] = count
            }
            return profile
        }

        val profile = IntArray(width)
        for (x in 0 until width) {
            var count = 0
            for (y in 1 until height) {
                if (binary[y * width + x] != binary[(y - 1) * width + x]) {
                    count += 1
                }
            }
            profile[x] = count
        }
        return profile
    }

    private fun smoothProfile(profile: IntArray, windowSize: Int = 5): DoubleArray {
        val half = windowSize / 2
        val smoothed = DoubleArray(profile.size)
        for (index in profile.indices) {
            var sum = 0.0
            var count = 0
            for (offset in -half..half) {
                val target = index + offset
                if (target in profile.indices) {
                    sum += profile[target]
                    count += 1
                }
            }
            smoothed[index] = if (count > 0) sum / count else 0.0
        }
        return smoothed
    }

    private fun findCandidateBands(profile: IntArray, minLength: Int): List<Band> {
        val size = profile.size
        val smoothed = smoothProfile(profile, 5)
        var maxValue = 0.0
        for (value in smoothed) {
            if (value > maxValue) {
                maxValue = value
            }
        }
        if (maxValue <= 0.0) {
            return emptyList()
        }

        val bands = ArrayList<Band>()
        fun addBand(rawStart: Int, rawEnd: Int, score: Double) {
            var start = rawStart.coerceIn(0, size - 1)
            var end = rawEnd.coerceIn(start + 1, size)
            if (end - start < minLength) {
                val center = (start + end) / 2.0
                start = (center - minLength / 2.0).roundToInt().coerceIn(0, size -
                    minLength.coerceAtMost(size))
                end = (start + minLength).coerceAtMost(size)
                start = (end - minLength).coerceAtLeast(0)
            }
            if (end <= start) {
                return
            }
            bands.add(Band(start, end, end - start, score))
        }

        val threshold = maxValue * 0.35
        val groups = ArrayList<Band>()
        var index = 0
        while (index < smoothed.size) {
            if (smoothed[index] < threshold) {
                index += 1
                continue
            }
            val start = index
            var end = index
            var sum = 0.0
            var gap = 0
            var cursor = index
            while (cursor < smoothed.size) {
                if (smoothed[cursor] >= threshold) {
                    end = cursor
                    sum += smoothed[cursor]
                    gap = 0
                } else {
                    gap += 1
                    if (gap > 1) {
                        break
                    }
                }
                cursor += 1
            }
            val length = end - start + 1
            if (length >= minLength) {
                groups.add(Band(start, end + 1, length, sum * sqrt(length.toDouble())))
            }
            index = cursor
        }
        groups.sortByDescending { it.score }
        for (group in groups.take(2)) {
            if (group.length <= size * 0.72) {
                addBand(group.start, group.end, group.score)
            }
        }

        val windows = listOf(
            max(minLength, (size * 0.05).roundToInt()),
            max(minLength * 2, (size * 0.10).roundToInt()),
            max(minLength * 3, (size * 0.18).roundToInt()),
            max(minLength * 4, (size * 0.28).roundToInt()),
        ).filter { it >= minLength && it <= size }.distinct()

        for (windowSize in windows) {
            val prefix = DoubleArray(size + 1)
            for (position in 0 until size) {
                prefix[position + 1] = prefix[position] + smoothed[position]
            }
            val peaks = ArrayList<WindowPeak>()
            for (start in 0..size - windowSize) {
                val value = (prefix[start + windowSize] - prefix[start]) / windowSize
                peaks.add(
                    WindowPeak(
                        start = start,
                        end = start + windowSize,
                        value = value,
                        center = start + windowSize / 2.0,
                    ),
                )
            }
            peaks.sortByDescending { it.value }
            var taken = 0
            val chosenCenters = ArrayList<Double>()
            for (peak in peaks) {
                val minDistance = max(minLength.toDouble(), windowSize * 0.45)
                if (chosenCenters.any { abs(it - peak.center) < minDistance }) {
                    continue
                }
                chosenCenters.add(peak.center)
                addBand(peak.start, peak.end, peak.value * windowSize * sqrt(windowSize.toDouble()))
                taken += 1
                if (taken >= 3) {
                    break
                }
            }
        }

        bands.sortByDescending { it.score }
        val unique = ArrayList<Band>()
        for (band in bands) {
            if (unique.any { abs(it.start - band.start) <= 2 && abs(it.end - band.end) <= 2 }) {
                continue
            }
            unique.add(band)
        }
        return unique.take(14)
    }

    private fun darkFractionAlong(
        binary: ByteArray,
        width: Int,
        axisX: Boolean,
        bandStart: Int,
        bandEnd: Int,
        position: Int,
    ): Double {
        val bandLength = bandEnd - bandStart
        if (bandLength <= 0) {
            return 0.0
        }
        var dark = 0
        if (axisX) {
            for (y in bandStart until bandEnd) {
                dark += binary[y * width + position].toInt()
            }
        } else {
            val offset = position * width
            for (x in bandStart until bandEnd) {
                dark += binary[offset + x].toInt()
            }
        }
        return dark.toDouble() / bandLength
    }

    private fun findExtents(
        binary: ByteArray,
        width: Int,
        height: Int,
        axisX: Boolean,
        bandStart: Int,
        bandEnd: Int,
        minExtent: Int,
    ): List<Extent> {
        val size = if (axisX) width else height
        val activeThreshold = 0.22
        val active = BooleanArray(size)
        val fractions = DoubleArray(size)
        for (position in 0 until size) {
            val fraction = darkFractionAlong(binary, width, axisX, bandStart, bandEnd, position)
            fractions[position] = fraction
            active[position] = fraction >= activeThreshold
        }

        val activeWidths = ArrayList<Int>()
        var cursor = 0
        while (cursor < size) {
            if (!active[cursor]) {
                cursor += 1
                continue
            }
            val start = cursor
            while (cursor < size && active[cursor]) {
                cursor += 1
            }
            val runWidth = cursor - start
            if (runWidth >= 1) {
                activeWidths.add(runWidth)
            }
        }
        activeWidths.sort()
        val estimatedModule = if (activeWidths.isEmpty()) {
            1
        } else {
            activeWidths[((activeWidths.size - 1) * 0.2).toInt().coerceIn(0, activeWidths.size - 1)]
        }
        val maxGap = max(4, (estimatedModule * 6f).roundToInt())

        val groups = ArrayList<Extent>()
        var position = 0
        while (position < size) {
            if (!active[position]) {
                position += 1
                continue
            }
            val start = position
            var end = position + 1
            var gap = 0
            var darkSum = fractions[position]
            var scan = position + 1
            while (scan < size) {
                if (active[scan]) {
                    end = scan + 1
                    darkSum += fractions[scan]
                    gap = 0
                } else {
                    gap += 1
                    if (gap > maxGap) {
                        break
                    }
                }
                scan += 1
            }
            val length = end - start
            if (length >= minExtent) {
                groups.add(Extent(start, end, length, length + darkSum * 4.0))
            }
            position = scan
        }
        groups.sortByDescending { it.score }
        return groups.take(3)
    }

    private fun refineBand(
        binary: ByteArray,
        width: Int,
        height: Int,
        axisX: Boolean,
        bandStart: Int,
        bandEnd: Int,
        readStart: Int,
        readEnd: Int,
    ): Pair<Int, Int> {
        val size = if (axisX) height else width
        val active = BooleanArray(size)
        val span = readEnd - readStart
        if (span <= 0) {
            return bandStart to bandEnd
        }

        for (position in 0 until size) {
            var dark = 0
            if (axisX) {
                val offset = position * width
                for (x in readStart until readEnd) {
                    dark += binary[offset + x].toInt()
                }
            } else {
                for (y in readStart until readEnd) {
                    dark += binary[y * width + position].toInt()
                }
            }
            active[position] = dark.toDouble() / span >= 0.22
        }

        var bestStart = bandStart
        var bestEnd = bandEnd
        var bestLength = -1
        var position = bandStart
        while (position < bandEnd && position < size) {
            if (!active[position]) {
                position += 1
                continue
            }
            val start = position
            while (position < bandEnd && position < size && active[position]) {
                position += 1
            }
            val length = position - start
            if (length > bestLength) {
                bestLength = length
                bestStart = start
                bestEnd = position
            }
        }
        return if (bestLength > 0) bestStart to bestEnd else bandStart to bandEnd
    }

    private fun binaryLineRuns(
        binary: ByteArray,
        width: Int,
        axisX: Boolean,
        fixed: Int,
        readStart: Int,
        readEnd: Int,
    ): List<Int> {
        val runs = ArrayList<Int>()
        var started = false
        var current = 0
        var runLength = 0

        fun flush() {
            if (runLength > 0) {
                runs.add(runLength)
            }
            runLength = 0
        }

        for (position in readStart until readEnd) {
            val dark = if (axisX) {
                binary[fixed * width + position]
            } else {
                binary[position * width + fixed]
            }
            val value = if (dark.toInt() != 0) 1 else 0

            if (!started) {
                if (value == 0) {
                    continue
                }
                started = true
                current = 1
                runLength = 1
                continue
            }

            if (value == current) {
                runLength += 1
            } else {
                flush()
                current = value
                runLength = 1
            }
        }

        if (started) {
            if (current != 0) {
                flush()
            } else {
                runLength = 0
            }
        }
        return runs
    }

    private fun medianWidth(values: List<Int>): Double {
        if (values.isEmpty()) {
            return 0.0
        }
        val sorted = values.sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 0) {
            (sorted[middle - 1] + sorted[middle]) / 2.0
        } else {
            sorted[middle].toDouble()
        }
    }

    private fun estimateModuleWidth(widths: List<Double>): ModuleEstimate? {
        if (widths.isEmpty()) {
            return null
        }
        val maxModulesPerRun = 4
        val sorted = widths.sorted()
        val candidates = ArrayList<Double>()
        fun addCandidate(value: Double) {
            val rounded = (value * 1000.0).roundToInt() / 1000.0
            if (!rounded.isFinite() || rounded <= 0.0) {
                return
            }
            if (candidates.any { abs(it - rounded) < max(0.02, rounded * 0.01) }) {
                return
            }
            candidates.add(rounded)
        }

        for (fraction in listOf(0.05, 0.1, 0.15, 0.2, 0.25, 0.3, 0.35, 0.45)) {
            val index = min(sorted.size - 1, floor((sorted.size - 1) * fraction).toInt())
            addCandidate(sorted[index])
        }
        val uniqueWidths = ArrayList<Double>()
        for (width in sorted) {
            val rounded = (width * 100.0).roundToInt() / 100.0
            if (uniqueWidths.none { abs(it - rounded) < 0.01 }) {
                uniqueWidths.add(rounded)
            }
            if (uniqueWidths.size >= 20) {
                break
            }
        }
        for (width in uniqueWidths.take(12)) {
            addCandidate(width)
            addCandidate(width / 2.0)
            addCandidate(width / 3.0)
            addCandidate(width / 4.0)
        }

        fun evaluate(moduleWidth: Double): ModuleEstimate {
            var error = 0.0
            var totalModules = 0
            val quantized = ArrayList<Int>(widths.size)
            for (width in widths) {
                val exact = width / moduleWidth
                val quantizedWidth = min(maxModulesPerRun, max(1, exact.roundToInt()))
                val delta = exact - quantizedWidth
                error += delta * delta
                totalModules += quantizedWidth
                quantized.add(quantizedWidth)
            }
            return ModuleEstimate(
                moduleWidth = moduleWidth,
                error = error / widths.size,
                totalModules = totalModules,
                quantized = quantized,
            )
        }

        var best: ModuleEstimate? = null
        for (initial in candidates) {
            var moduleWidth = initial
            for (iteration in 0 until 4) {
                if (!moduleWidth.isFinite() || moduleWidth <= 0.0) {
                    break
                }
                val evaluation = evaluate(moduleWidth)
                val currentBest = best
                val isBetter = currentBest == null ||
                    evaluation.error < currentBest.error - 1e-9 ||
                    (abs(evaluation.error - currentBest.error) <= 1e-9 &&
                        moduleWidth > currentBest.moduleWidth)
                if (isBetter) {
                    best = evaluation
                }

                var numerator = 0.0
                var denominator = 0.0
                for (index in widths.indices) {
                    val quantizedWidth = evaluation.quantized[index]
                    numerator += widths[index] * quantizedWidth
                    denominator += quantizedWidth * quantizedWidth
                }
                val refined = if (denominator > 0.0) numerator / denominator else moduleWidth
                if (!refined.isFinite() || abs(refined - moduleWidth) < 1e-4) {
                    break
                }
                moduleWidth = refined
            }
        }
        return best
    }

    private fun evaluateCandidate(
        binary: ByteArray,
        width: Int,
        height: Int,
        axisX: Boolean,
        band: Band,
        extent: Extent,
        minExtent: Int,
        minBand: Int,
    ): Candidate? {
        var refinedStart = band.start
        var refinedEnd = band.end
        val (candidateStart, candidateEnd) = refineBand(
            binary,
            width,
            height,
            axisX,
            band.start,
            band.end,
            extent.start,
            extent.end,
        )
        if (candidateEnd - candidateStart >= minBand) {
            refinedStart = candidateStart
            refinedEnd = candidateEnd
        }

        val refinedExtents = findExtents(
            binary,
            width,
            height,
            axisX,
            refinedStart,
            refinedEnd,
            minExtent,
        )
        val extentSpan = max(8, ((extent.end - extent.start) * 0.2).roundToInt())
        val chosenExtent = refinedExtents.firstOrNull {
            abs(it.start - extent.start) <= extentSpan && abs(it.end - extent.end) <= extentSpan
        } ?: refinedExtents.firstOrNull() ?: extent

        val bandLength = refinedEnd - refinedStart
        val samples = ArrayList<List<Int>>()
        val sampleCount = 11
        for (index in 0 until sampleCount) {
            val fraction = 0.14 + 0.72 * index / max(1, sampleCount - 1)
            val fixed = (refinedStart + bandLength * fraction).roundToInt()
                .coerceIn(refinedStart, refinedEnd - 1)
            val runs = binaryLineRuns(binary, width, axisX, fixed, chosenExtent.start, chosenExtent.end)
            if (runs.size >= 7) {
                samples.add(runs)
            }
        }
        if (samples.isEmpty()) {
            return null
        }

        val counts = LinkedHashMap<Int, Int>()
        for (runs in samples) {
            counts[runs.size] = (counts[runs.size] ?: 0) + 1
        }
        var chosenCount = samples[0].size
        var chosenFrequency = 0
        for ((count, frequency) in counts) {
            if (
                frequency > chosenFrequency ||
                (frequency == chosenFrequency &&
                    abs(count - samples[0].size) < abs(chosenCount - samples[0].size))
            ) {
                chosenCount = count
                chosenFrequency = frequency
            }
        }

        val matching = samples.filter { it.size == chosenCount }
        val rawRuns = ArrayList<Double>(chosenCount)
        for (index in 0 until chosenCount) {
            rawRuns.add(medianWidth(matching.map { it[index] }))
        }
        if (rawRuns.size > BarcodeVector.MAX_RUNS) {
            return null
        }

        val estimate = estimateModuleWidth(rawRuns) ?: return null
        if (!estimate.moduleWidth.isFinite() || estimate.moduleWidth <= 0.0) {
            return null
        }
        val runs = estimate.quantized
        if (runs.size < 7) {
            return null
        }
        val totalModules = estimate.totalModules
        if (totalModules <= 0 || totalModules > BarcodeVector.MAX_MODULES) {
            return null
        }

        val heightModules = (bandLength / estimate.moduleWidth).roundToInt()
        val computedHeight = if (heightModules > 0) heightModules else BarcodeVector.DEFAULT_HEIGHT
        val barHeight = computedHeight.coerceIn(10, 80)
        val coverage = matching.size.toDouble() / max(1, samples.size)
        var quality = estimate.error + (1.0 - coverage) * 0.5
        if (totalModules > 350) {
            quality += (totalModules - 350) / 800.0
        }
        if (runs.size < 15) {
            quality += 0.08
        }

        val vector = BarcodeVector.normalize(
            runs = runs,
            quietZone = BarcodeVector.DEFAULT_QUIET_ZONE,
            height = barHeight,
            verified = false,
        ) ?: return null
        val signature = "${if (axisX) "x" else "y"}:${runs.joinToString(",")}"
        return Candidate(vector, axisX, quality, signature)
    }
}
