import test from 'node:test';
import assert from 'node:assert/strict';
import {
    buildRunsSvg,
    isLinearFormat,
    normalizeCodeVector,
    normalizeRuns,
    traceBarcode,
    traceBarcodeCandidates,
} from '../../resources/js/barcode-vector.js';

function makeImage(width, height, bars, { axis = 'x', module = 2, start = 40, thickness = 90, crossStart = 30 } = {}) {
    const data = new Uint8ClampedArray(width * height * 4);
    for (let index = 0; index < width * height; index += 1) {
        data[index * 4] = 255;
        data[index * 4 + 1] = 255;
        data[index * 4 + 2] = 255;
        data[index * 4 + 3] = 255;
    }

    let cursor = start;
    for (let barIndex = 0; barIndex < bars.length; barIndex += 1) {
        const widthPx = bars[barIndex] * module;
        if (barIndex % 2 === 0) {
            for (let offset = 0; offset < widthPx; offset += 1) {
                const position = cursor + offset;
                if (axis === 'x') {
                    for (let y = crossStart; y < crossStart + thickness; y += 1) {
                        const pixel = (y * width + position) * 4;
                        data[pixel] = 0;
                        data[pixel + 1] = 0;
                        data[pixel + 2] = 0;
                    }
                } else {
                    for (let x = crossStart; x < crossStart + thickness; x += 1) {
                        const pixel = (position * width + x) * 4;
                        data[pixel] = 0;
                        data[pixel + 1] = 0;
                        data[pixel + 2] = 0;
                    }
                }
            }
        }
        cursor += widthPx;
    }

    return { width, height, data };
}

const SAMPLE_RUNS = [
    2, 1, 1, 2, 3, 1, 1, 2, 2, 1, 3, 1, 1, 2, 4, 1,
    2, 1, 1, 3, 2, 1, 2, 2, 1, 3, 1, 1, 3, 1, 2,
];

test('normalizes run widths and rejects malformed vectors', () => {
    assert.deepEqual(normalizeRuns([2, 1.4, 0, -1, '3']), []);
    assert.deepEqual(normalizeRuns([2, 1, 3.2]), [2, 1, 3]);
    assert.equal(normalizeCodeVector({ runs: [3, 1, 2] }).quietZone, 10);
    assert.equal(normalizeCodeVector({ runs: [3, 1] }), null);
    assert.equal(normalizeCodeVector({ runs: [5000, 1, 2] }), null);
});

test('builds a crisp SVG for a run-length barcode', () => {
    const svg = buildRunsSvg({ runs: [2, 1, 2], quietZone: 10, height: 20 });
    assert.match(svg, /^<svg /);
    assert.match(svg, /shape-rendering="crispEdges"/);
    assert.match(svg, /viewBox="0 0 25 20"/);
    assert.equal((svg.match(/<rect x="/g) || []).length, 2);
    assert.equal(buildRunsSvg({ runs: [1] }), '');
});

test('extracts horizontal bars from a synthetic image', () => {
    const image = makeImage(230, 160, SAMPLE_RUNS, { axis: 'x', module: 2, start: 30, crossStart: 35, thickness: 90 });
    const traced = traceBarcode(image);
    assert.ok(traced);
    assert.deepEqual(traced.runs, SAMPLE_RUNS);
    assert.equal(traced.axis, 'x');
    assert.equal(traced.verified, false);
});

test('extracts wide bars without hollowing them out', () => {
    const image = makeImage(330, 180, SAMPLE_RUNS, { axis: 'x', module: 4, start: 50, crossStart: 40, thickness: 100 });
    const traced = traceBarcode(image);
    assert.ok(traced);
    assert.deepEqual(traced.runs, SAMPLE_RUNS);
});

test('extracts rotated bars from a synthetic image', () => {
    const image = makeImage(180, 230, SAMPLE_RUNS, { axis: 'y', module: 2, start: 30, crossStart: 35, thickness: 90 });
    const traced = traceBarcode(image);
    assert.ok(traced);
    assert.deepEqual(traced.runs, SAMPLE_RUNS);
    assert.equal(traced.axis, 'y');
});

test('returns ranked candidates for multi-threshold tracing', () => {
    const image = makeImage(330, 180, SAMPLE_RUNS, { axis: 'x', module: 4, start: 50, crossStart: 40, thickness: 100 });
    const candidates = traceBarcodeCandidates(image, { maxCandidates: 6 });
    assert.ok(candidates.length >= 1);
    assert.ok(candidates.length <= 6);
    assert.deepEqual(candidates[0].runs, SAMPLE_RUNS);
    assert.equal(candidates[0].axis, 'x');
});

test('recognizes all linear barcode formats', () => {
    for (const format of ['code128', 'code39', 'code93', 'itf', 'ean13', 'ean8', 'upca', 'codabar']) {
        assert.equal(isLinearFormat(format), true);
    }
    assert.equal(isLinearFormat('qr'), false);
    assert.equal(isLinearFormat('datamatrix'), false);
});
