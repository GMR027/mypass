const MAX_VECTOR_RUNS = 2000;
const MAX_VECTOR_MODULES = 4096;
const DEFAULT_QUIET_ZONE = 10;
const DEFAULT_VECTOR_HEIGHT = 16;

const LINEAR_FORMATS = new Set([
    'code128',
    'code39',
    'code93',
    'itf',
    'ean13',
    'ean8',
    'upca',
    'codabar',
]);

function isLinearFormat(format) {
    return LINEAR_FORMATS.has(format);
}

function normalizeRuns(source) {
    if (!Array.isArray(source)) {
        return [];
    }

    const runs = [];
    for (const value of source.slice(0, MAX_VECTOR_RUNS)) {
        const width = Math.round(Number(value));
        if (!Number.isFinite(width) || width <= 0) {
            return [];
        }
        runs.push(width);
    }

    return runs;
}

function normalizeCodeVector(source) {
    if (!source || typeof source !== 'object') {
        return null;
    }

    const runs = normalizeRuns(source.runs);
    if (runs.length < 3) {
        return null;
    }

    const totalModules = runs.reduce((sum, width) => sum + width, 0);
    if (totalModules <= 0 || totalModules > MAX_VECTOR_MODULES) {
        return null;
    }

    const quietZone = Number.isFinite(Number(source.quietZone))
        ? Math.min(64, Math.max(0, Math.round(Number(source.quietZone))))
        : DEFAULT_QUIET_ZONE;
    const height = Number.isFinite(Number(source.height))
        ? Math.min(160, Math.max(6, Math.round(Number(source.height))))
        : DEFAULT_VECTOR_HEIGHT;

    return {
        runs,
        quietZone,
        height,
        verified: Boolean(source.verified),
    };
}

function buildRunsSvg(source, options = {}) {
    const vector = normalizeCodeVector(source);
    if (!vector) {
        return '';
    }

    const { runs, quietZone, height } = vector;
    const totalModules = runs.reduce((sum, width) => sum + width, 0);
    const width = totalModules + quietZone * 2;
    const rects = [];
    let x = quietZone;

    for (let index = 0; index < runs.length; index += 1) {
        const run = runs[index];
        if (index % 2 === 0) {
            rects.push(`<rect x="${x}" y="0" width="${run}" height="${height}"/>`);
        }
        x += run;
    }

    const scale = options.width ? Math.max(1, Number(options.width)) / width : 1;
    const pixelWidth = Math.max(1, Math.round(width * scale));
    const pixelHeight = Math.max(1, Math.round(height * scale));

    return `<svg xmlns="http://www.w3.org/2000/svg" width="${pixelWidth}" height="${pixelHeight}" viewBox="0 0 ${width} ${height}" shape-rendering="crispEdges"><rect width="${width}" height="${height}" fill="#ffffff"/><g fill="#000000">${rects.join('')}</g></svg>`;
}

function _grayFromImageData(imageData) {
    const { data, width, height } = imageData;
    const gray = new Uint8Array(width * height);
    for (let index = 0, pixel = 0; index < gray.length; index += 1, pixel += 4) {
        gray[index] = Math.round(
            data[pixel] * 0.299 + data[pixel + 1] * 0.587 + data[pixel + 2] * 0.114,
        );
    }
    return { gray, width, height };
}

function _binarizeAdaptive(gray, width, height) {
    const stride = width + 1;
    const integral = new Uint32Array(stride * (height + 1));

    for (let y = 0; y < height; y += 1) {
        let rowSum = 0;
        for (let x = 0; x < width; x += 1) {
            rowSum += gray[y * width + x];
            integral[(y + 1) * stride + x + 1] = integral[y * stride + x + 1] + rowSum;
        }
    }

    const radius = Math.max(12, Math.min(80, Math.floor(Math.min(width, height) / 8)));
    const binary = new Uint8Array(width * height);

    for (let y = 0; y < height; y += 1) {
        const top = Math.max(0, y - radius);
        const bottom = Math.min(height - 1, y + radius);
        for (let x = 0; x < width; x += 1) {
            const left = Math.max(0, x - radius);
            const right = Math.min(width - 1, x + radius);
            const count = (right - left + 1) * (bottom - top + 1);
            const sum = integral[(bottom + 1) * stride + right + 1]
                - integral[top * stride + right + 1]
                - integral[(bottom + 1) * stride + left]
                + integral[top * stride + left];
            const mean = sum / count;
            const value = gray[y * width + x];
            binary[y * width + x] = value < mean - 10 ? 1 : 0;
        }
    }

    return binary;
}

function _otsuThreshold(gray) {
    const histogram = new Uint32Array(256);
    for (let index = 0; index < gray.length; index += 1) {
        histogram[gray[index]] += 1;
    }
    let totalSum = 0;
    for (let value = 0; value < 256; value += 1) {
        totalSum += value * histogram[value];
    }

    const total = gray.length;
    let backgroundWeight = 0;
    let backgroundSum = 0;
    let bestVariance = -1;
    let threshold = 127;
    for (let value = 0; value < 256; value += 1) {
        backgroundWeight += histogram[value];
        if (backgroundWeight === 0) {
            continue;
        }
        const foregroundWeight = total - backgroundWeight;
        if (foregroundWeight === 0) {
            break;
        }
        backgroundSum += value * histogram[value];
        const backgroundMean = backgroundSum / backgroundWeight;
        const foregroundMean = (totalSum - backgroundSum) / foregroundWeight;
        const variance = backgroundWeight * foregroundWeight *
            (backgroundMean - foregroundMean) * (backgroundMean - foregroundMean);
        if (variance > bestVariance) {
            bestVariance = variance;
            threshold = value;
        }
    }
    return threshold;
}

function _binarizeGlobal(gray, width, height, threshold) {
    const binary = new Uint8Array(width * height);
    for (let index = 0; index < binary.length; index += 1) {
        binary[index] = gray[index] <= threshold ? 1 : 0;
    }
    return binary;
}

function _transitionProfile(binary, width, height, axis) {
    if (axis === 'x') {
        const profile = new Uint32Array(height);
        for (let y = 0; y < height; y += 1) {
            const offset = y * width;
            let count = 0;
            for (let x = 1; x < width; x += 1) {
                if (binary[offset + x] !== binary[offset + x - 1]) {
                    count += 1;
                }
            }
            profile[y] = count;
        }
        return profile;
    }

    const profile = new Uint32Array(width);
    for (let x = 0; x < width; x += 1) {
        let count = 0;
        for (let y = 1; y < height; y += 1) {
            if (binary[y * width + x] !== binary[(y - 1) * width + x]) {
                count += 1;
            }
        }
        profile[x] = count;
    }
    return profile;
}

function _smoothProfile(profile, windowSize = 5) {
    const half = Math.floor(windowSize / 2);
    const smoothed = new Float64Array(profile.length);
    for (let index = 0; index < profile.length; index += 1) {
        let sum = 0;
        let count = 0;
        for (let offset = -half; offset <= half; offset += 1) {
            const sample = profile[index + offset];
            if (sample !== undefined) {
                sum += sample;
                count += 1;
            }
        }
        smoothed[index] = count > 0 ? sum / count : 0;
    }
    return smoothed;
}

function _findCandidateBands(profile, minLength) {
    const size = profile.length;
    const smoothed = _smoothProfile(profile, 5);
    let max = 0;
    for (const value of smoothed) {
        if (value > max) {
            max = value;
        }
    }
    if (max <= 0) {
        return [];
    }

    const bands = [];
    const addBand = (rawStart, rawEnd, score) => {
        let start = Math.max(0, Math.min(size - 1, Math.round(rawStart)));
        let end = Math.max(start + 1, Math.min(size, Math.round(rawEnd)));
        if (end - start < minLength) {
            const center = (start + end) / 2;
            start = Math.max(0, Math.round(center - minLength / 2));
            end = Math.min(size, start + minLength);
            start = Math.max(0, end - minLength);
        }
        if (end <= start) {
            return;
        }
        bands.push({ start, end, length: end - start, score });
    };

    const threshold = max * 0.35;
    const groups = [];
    let index = 0;
    while (index < smoothed.length) {
        if (smoothed[index] < threshold) {
            index += 1;
            continue;
        }
        const start = index;
        let end = index;
        let sum = 0;
        let gap = 0;
        let cursor = index;
        while (cursor < smoothed.length) {
            if (smoothed[cursor] >= threshold) {
                end = cursor;
                sum += smoothed[cursor];
                gap = 0;
            } else {
                gap += 1;
                if (gap > 1) {
                    break;
                }
            }
            cursor += 1;
        }
        const length = end - start + 1;
        if (length >= minLength) {
            groups.push({ start, end: end + 1, length, score: sum * Math.sqrt(length) });
        }
        index = cursor;
    }
    groups.sort((a, b) => b.score - a.score);
    groups.slice(0, 2).forEach((group) => {
        if (group.length <= size * 0.72) {
            addBand(group.start, group.end, group.score);
        }
    });

    const windows = [
        Math.max(minLength, Math.round(size * 0.05)),
        Math.max(minLength * 2, Math.round(size * 0.10)),
        Math.max(minLength * 3, Math.round(size * 0.18)),
        Math.max(minLength * 4, Math.round(size * 0.28)),
    ].filter((value, position, values) => (
        value >= minLength && value <= size && values.indexOf(value) === position
    ));

    for (const windowSize of windows) {
        const prefix = new Float64Array(size + 1);
        for (let position = 0; position < size; position += 1) {
            prefix[position + 1] = prefix[position] + smoothed[position];
        }
        const peaks = [];
        for (let start = 0; start + windowSize <= size; start += 1) {
            const value = (prefix[start + windowSize] - prefix[start]) / windowSize;
            peaks.push({ start, end: start + windowSize, value });
        }
        peaks.sort((a, b) => b.value - a.value);
        let taken = 0;
        const chosenCenters = [];
        for (const peak of peaks) {
            const center = (peak.start + peak.end) / 2;
            if (chosenCenters.some((other) => Math.abs(other - center) < Math.max(minLength, windowSize * 0.45))) {
                continue;
            }
            chosenCenters.push(center);
            addBand(peak.start, peak.end, peak.value * windowSize * Math.sqrt(windowSize));
            taken += 1;
            if (taken >= 3) {
                break;
            }
        }
    }

    bands.sort((a, b) => b.score - a.score);
    const unique = [];
    for (const band of bands) {
        if (unique.some((other) => (
            Math.abs(other.start - band.start) <= 2 && Math.abs(other.end - band.end) <= 2
        ))) {
            continue;
        }
        unique.push(band);
    }
    return unique.slice(0, 14);
}

function _darkFractionAlong(binary, width, axis, bandStart, bandEnd, position) {
    const bandLength = bandEnd - bandStart;
    if (bandLength <= 0) {
        return 0;
    }
    let dark = 0;
    if (axis === 'x') {
        const x = position;
        for (let y = bandStart; y < bandEnd; y += 1) {
            dark += binary[y * width + x];
        }
    } else {
        const y = position;
        for (let x = bandStart; x < bandEnd; x += 1) {
            dark += binary[y * width + x];
        }
    }
    return dark / bandLength;
}

function _findExtents(binary, width, height, axis, bandStart, bandEnd, minExtent) {
    const size = axis === 'x' ? width : height;
    const activeThreshold = 0.22;

    const active = new Uint8Array(size);
    const fractions = new Float64Array(size);
    for (let position = 0; position < size; position += 1) {
        const fraction = _darkFractionAlong(binary, width, axis, bandStart, bandEnd, position);
        fractions[position] = fraction;
        active[position] = fraction >= activeThreshold ? 1 : 0;
    }

    const activeWidths = [];
    let cursor = 0;
    while (cursor < size) {
        if (!active[cursor]) {
            cursor += 1;
            continue;
        }
        const start = cursor;
        while (cursor < size && active[cursor]) {
            cursor += 1;
        }
        const runWidth = cursor - start;
        if (runWidth >= 1) {
            activeWidths.push(runWidth);
        }
    }
    activeWidths.sort((a, b) => a - b);
    const estimatedModule = activeWidths[Math.floor((activeWidths.length - 1) * 0.2)] || 1;
    const maxGap = Math.max(4, Math.round(estimatedModule * 6));

    const groups = [];
    let position = 0;
    while (position < size) {
        if (!active[position]) {
            position += 1;
            continue;
        }

        const start = position;
        let end = position + 1;
        let gap = 0;
        let darkSum = fractions[position];
        let scan = position + 1;
        while (scan < size) {
            if (active[scan]) {
                end = scan + 1;
                darkSum += fractions[scan];
                gap = 0;
            } else {
                gap += 1;
                if (gap > maxGap) {
                    break;
                }
            }
            scan += 1;
        }

        const length = end - start;
        if (length >= minExtent) {
            groups.push({ start, end, length, score: length + darkSum * 4 });
        }
        position = scan;
    }

    groups.sort((a, b) => b.score - a.score);
    return groups.slice(0, 3);
}

function _refineBand(binary, width, height, axis, bandStart, bandEnd, readStart, readEnd) {
    const size = axis === 'x' ? height : width;
    const active = new Uint8Array(size);
    const span = readEnd - readStart;
    if (span <= 0) {
        return { start: bandStart, end: bandEnd };
    }

    for (let position = 0; position < size; position += 1) {
        let dark = 0;
        if (axis === 'x') {
            const y = position;
            for (let x = readStart; x < readEnd; x += 1) {
                dark += binary[y * width + x];
            }
        } else {
            const x = position;
            for (let y = readStart; y < readEnd; y += 1) {
                dark += binary[y * width + x];
            }
        }
        active[position] = dark / span >= 0.22 ? 1 : 0;
    }

    let best = null;
    let position = bandStart;
    while (position < bandEnd && position < size) {
        if (!active[position]) {
            position += 1;
            continue;
        }
        const start = position;
        let cursor = position + 1;
        while (cursor < bandEnd && cursor < size && active[cursor]) {
            cursor += 1;
        }
        const length = cursor - start;
        if (!best || length > best.length) {
            best = { start, end: cursor, length };
        }
        position = cursor;
    }

    return best ? { start: best.start, end: best.end } : { start: bandStart, end: bandEnd };
}

function _binaryLineRuns(binary, width, axis, fixed, readStart, readEnd) {
    const runs = [];
    let started = false;
    let current = 0;
    let runLength = 0;

    const flush = () => {
        if (runLength > 0) {
            runs.push(runLength);
            runLength = 0;
        }
    };

    for (let position = readStart; position < readEnd; position += 1) {
        const dark = axis === 'x'
            ? binary[fixed * width + position]
            : binary[position * width + fixed];
        const value = dark ? 1 : 0;

        if (!started) {
            if (value === 0) {
                continue;
            }
            started = true;
            current = 1;
            runLength = 1;
            continue;
        }

        if (value === current) {
            runLength += 1;
        } else {
            flush();
            current = value;
            runLength = 1;
        }
    }

    if (started) {
        if (current === 0) {
            runLength = 0;
        }
        flush();
    }

    return runs;
}

function _median(values) {
    if (!values.length) {
        return 0;
    }
    const sorted = [...values].sort((a, b) => a - b);
    const middle = Math.floor(sorted.length / 2);
    return sorted.length % 2 === 0
        ? (sorted[middle - 1] + sorted[middle]) / 2
        : sorted[middle];
}

function _estimateModuleWidth(widths) {
    if (!widths.length) {
        return null;
    }
    const maxModulesPerRun = 4;
    const sorted = [...widths].sort((a, b) => a - b);
    const candidates = [];
    const addCandidate = (value) => {
        const rounded = Math.round(value * 1000) / 1000;
        if (!Number.isFinite(rounded) || rounded <= 0) {
            return;
        }
        if (!candidates.some((existing) => Math.abs(existing - rounded) < Math.max(0.02, rounded * 0.01))) {
            candidates.push(rounded);
        }
    };

    for (const fraction of [0.05, 0.1, 0.15, 0.2, 0.25, 0.3, 0.35, 0.45]) {
        addCandidate(sorted[Math.min(sorted.length - 1, Math.floor((sorted.length - 1) * fraction))]);
    }
    const uniqueWidths = [];
    for (const width of sorted) {
        const rounded = Math.round(width * 100) / 100;
        if (!uniqueWidths.some((existing) => Math.abs(existing - rounded) < 0.01)) {
            uniqueWidths.push(rounded);
        }
        if (uniqueWidths.length >= 20) {
            break;
        }
    }
    for (const width of uniqueWidths.slice(0, 12)) {
        addCandidate(width);
        addCandidate(width / 2);
        addCandidate(width / 3);
        addCandidate(width / 4);
    }

    const evaluate = (moduleWidth) => {
        let error = 0;
        let totalModules = 0;
        const quantized = new Array(widths.length);
        for (let index = 0; index < widths.length; index += 1) {
            const exact = widths[index] / moduleWidth;
            const quantizedWidth = Math.min(maxModulesPerRun, Math.max(1, Math.round(exact)));
            const delta = exact - quantizedWidth;
            error += delta * delta;
            totalModules += quantizedWidth;
            quantized[index] = quantizedWidth;
        }
        return {
            error: error / widths.length,
            totalModules,
            quantized,
        };
    };

    let best = null;
    for (const initial of candidates) {
        let moduleWidth = initial;
        for (let iteration = 0; iteration < 4; iteration += 1) {
            if (!Number.isFinite(moduleWidth) || moduleWidth <= 0) {
                break;
            }
            const evaluation = evaluate(moduleWidth);
            const isBetter = !best
                || evaluation.error < best.error - 1e-9
                || (Math.abs(evaluation.error - best.error) <= 1e-9 && moduleWidth > best.moduleWidth);
            if (isBetter) {
                best = { moduleWidth, ...evaluation };
            }

            let numerator = 0;
            let denominator = 0;
            for (let index = 0; index < widths.length; index += 1) {
                const quantizedWidth = evaluation.quantized[index];
                numerator += widths[index] * quantizedWidth;
                denominator += quantizedWidth * quantizedWidth;
            }
            const refined = denominator > 0 ? numerator / denominator : moduleWidth;
            if (!Number.isFinite(refined) || Math.abs(refined - moduleWidth) < 1e-4) {
                break;
            }
            moduleWidth = refined;
        }
    }

    return best;
}

function _evaluateBarcodeCandidate(binary, width, height, axis, band, extent, minExtent, minBand) {
    let refinedStart = band.start;
    let refinedEnd = band.end;
    const refined = _refineBand(binary, width, height, axis, band.start, band.end, extent.start, extent.end);
    if (refined.end - refined.start >= minBand) {
        refinedStart = refined.start;
        refinedEnd = refined.end;
    }

    const refinedExtents = _findExtents(binary, width, height, axis, refinedStart, refinedEnd, minExtent);
    const extentSpan = Math.max(8, Math.round((extent.end - extent.start) * 0.2));
    const chosenExtent = refinedExtents.find((candidate) => (
        Math.abs(candidate.start - extent.start) <= extentSpan
        && Math.abs(candidate.end - extent.end) <= extentSpan
    )) || refinedExtents[0] || extent;

    const bandLength = refinedEnd - refinedStart;
    const samples = [];
    const sampleCount = 11;
    for (let index = 0; index < sampleCount; index += 1) {
        const fraction = 0.14 + (0.72 * index) / Math.max(1, sampleCount - 1);
        const fixed = Math.min(
            refinedEnd - 1,
            Math.max(refinedStart, Math.round(refinedStart + bandLength * fraction)),
        );
        const runs = _binaryLineRuns(binary, width, axis, fixed, chosenExtent.start, chosenExtent.end);
        if (runs.length >= 7) {
            samples.push(runs);
        }
    }
    if (!samples.length) {
        return null;
    }

    const counts = new Map();
    for (const runs of samples) {
        counts.set(runs.length, (counts.get(runs.length) || 0) + 1);
    }
    let chosenCount = samples[0].length;
    let chosenFrequency = 0;
    for (const [count, frequency] of counts.entries()) {
        if (
            frequency > chosenFrequency
            || (frequency === chosenFrequency && Math.abs(count - samples[0].length) < Math.abs(chosenCount - samples[0].length))
        ) {
            chosenCount = count
            chosenFrequency = frequency;
        }
    }

    const matching = samples.filter((runs) => runs.length === chosenCount);
    const rawRuns = [];
    for (let index = 0; index < chosenCount; index += 1) {
        rawRuns.push(_median(matching.map((runs) => runs[index])));
    }
    if (rawRuns.length > MAX_VECTOR_RUNS) {
        return null;
    }

    const estimate = _estimateModuleWidth(rawRuns);
    if (!estimate || !Number.isFinite(estimate.moduleWidth) || estimate.moduleWidth <= 0) {
        return null;
    }
    const runs = estimate.quantized;
    if (!runs || runs.length < 7) {
        return null;
    }
    const totalModules = estimate.totalModules;
    if (totalModules <= 0 || totalModules > MAX_VECTOR_MODULES) {
        return null;
    }

    const heightModules = Math.round(bandLength / estimate.moduleWidth);
    const barHeight = Math.min(80, Math.max(10, heightModules || DEFAULT_VECTOR_HEIGHT));
    const coverage = matching.length / Math.max(1, samples.length);
    const quality = estimate.error
        + (1 - coverage) * 0.5
        + (totalModules > 350 ? (totalModules - 350) / 800 : 0)
        + (runs.length < 15 ? 0.08 : 0);

    return {
        runs,
        quietZone: DEFAULT_QUIET_ZONE,
        height: barHeight,
        verified: false,
        axis,
        quality,
        debug: {
            band: { start: refinedStart, end: refinedEnd },
            extent: chosenExtent,
            rawRuns,
            moduleWidth: estimate.moduleWidth,
            error: estimate.error,
            totalModules,
            coverage,
            samples: samples.length,
        },
    };
}

function traceBarcodeCandidates(imageData, options = {}) {
    if (!imageData || !imageData.width || !imageData.height || !imageData.data) {
        return [];
    }

    const { gray, width, height } = _grayFromImageData(imageData);
    const otsu = _otsuThreshold(gray);
    const thresholds = [otsu, Math.min(250, otsu + 36)];
    const binaries = [_binarizeAdaptive(gray, width, height)];
    const seenThresholds = new Set();
    for (const threshold of thresholds) {
        if (seenThresholds.has(threshold)) {
            continue;
        }
        seenThresholds.add(threshold);
        binaries.push(_binarizeGlobal(gray, width, height, threshold));
    }

    const minBand = Math.max(8, Math.floor(Math.min(width, height) * 0.015));
    const candidates = [];
    for (const binary of binaries) {
        const rowsProfile = _transitionProfile(binary, width, height, 'x');
        const colsProfile = _transitionProfile(binary, width, height, 'y');
        const axes = [
            { axis: 'x', profile: rowsProfile, readSize: width },
            { axis: 'y', profile: colsProfile, readSize: height },
        ];

        for (const { axis, profile, readSize } of axes) {
            const bands = _findCandidateBands(profile, minBand);
            const minExtent = Math.max(24, Math.floor(readSize * 0.08));
            for (const band of bands) {
                const extents = _findExtents(binary, width, height, axis, band.start, band.end, minExtent).slice(0, 2);
                for (const extent of extents) {
                    const candidate = _evaluateBarcodeCandidate(
                        binary,
                        width,
                        height,
                        axis,
                        band,
                        extent,
                        minExtent,
                        minBand,
                    );
                    if (candidate) {
                        candidates.push(candidate);
                    }
                }
            }
        }
    }

    candidates.sort((a, b) => a.quality - b.quality);
    const unique = [];
    const seen = new Set();
    const limit = Math.max(1, Number(options.maxCandidates) || 12);
    for (const candidate of candidates) {
        const signature = `${candidate.axis}:${candidate.runs.join(',')}`;
        if (seen.has(signature)) {
            continue;
        }
        seen.add(signature);
        unique.push(candidate);
        if (unique.length >= limit) {
            break;
        }
    }
    return unique;
}

function traceBarcode(imageData, options = {}) {
    const candidates = traceBarcodeCandidates(imageData, { ...options, maxCandidates: 1 });
    const candidate = candidates[0];
    if (!candidate) {
        return null;
    }

    return {
        runs: candidate.runs,
        quietZone: candidate.quietZone,
        height: candidate.height,
        verified: false,
        axis: candidate.axis,
        ...(options.debug ? { quality: candidate.quality, debug: candidate.debug } : {}),
    };
}

function runsToCanvas(source, options = {}) {
    const vector = normalizeCodeVector(source);
    if (!vector) {
        return null;
    }
    if (typeof document === 'undefined') {
        return null;
    }

    const scale = Math.max(1, Math.round(Number(options.scale) || 4));
    const totalModules = vector.runs.reduce((sum, width) => sum + width, 0);
    const width = (totalModules + vector.quietZone * 2) * scale;
    const barHeight = vector.height * scale;
    const verticalPadding = Math.max(scale * 4, vector.quietZone * scale);
    const height = barHeight + verticalPadding * 2;

    const canvas = document.createElement('canvas');
    canvas.width = Math.max(1, Math.round(width));
    canvas.height = Math.max(1, Math.round(height));
    const context = canvas.getContext('2d');
    context.fillStyle = '#ffffff';
    context.fillRect(0, 0, canvas.width, canvas.height);
    context.fillStyle = '#000000';

    let x = vector.quietZone * scale;
    for (let index = 0; index < vector.runs.length; index += 1) {
        const run = vector.runs[index] * scale;
        if (index % 2 === 0) {
            context.fillRect(Math.round(x), Math.round(verticalPadding), Math.round(run), Math.round(barHeight));
        }
        x += run;
    }

    return canvas;
}

export {
    buildRunsSvg,
    DEFAULT_QUIET_ZONE,
    DEFAULT_VECTOR_HEIGHT,
    isLinearFormat,
    LINEAR_FORMATS,
    MAX_VECTOR_MODULES,
    MAX_VECTOR_RUNS,
    normalizeCodeVector,
    normalizeRuns,
    runsToCanvas,
    traceBarcode,
    traceBarcodeCandidates,
};
