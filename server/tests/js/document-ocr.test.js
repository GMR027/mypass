import test from 'node:test';
import assert from 'node:assert/strict';
import { layoutPdfText } from '../../resources/js/document-ocr.js';

test('reconstructs PDF rows from coordinates instead of content-stream order', () => {
    const items = [
        { str: 'Póliza:', width: 36, height: 10, transform: [10, 0, 0, 10, 20, 300] },
        { str: 'B8 46014535', width: 60, height: 10, transform: [10, 0, 0, 10, 70, 300] },
        { str: 'Vigencia:', width: 46, height: 10, transform: [10, 0, 0, 10, 220, 300] },
        { str: '07/Dic/2026', width: 60, height: 10, transform: [10, 0, 0, 10, 280, 300] },
        { str: 'Asegurado:', width: 52, height: 10, transform: [10, 0, 0, 10, 20, 280] },
        { str: 'EDGAR GUZMAN', width: 90, height: 10, transform: [10, 0, 0, 10, 90, 280] },
        { str: 'Reporte de siniestro:', width: 100, height: 10, transform: [10, 0, 0, 10, 20, 240] },
        { str: 'Resto del país:', width: 70, height: 10, transform: [10, 0, 0, 10, 20, 228] },
        { str: '800 834 3400', width: 75, height: 10, transform: [10, 0, 0, 10, 110, 228] },
    ];

    const text = layoutPdfText(items);
    const lines = text.split('\n');

    assert.equal(lines.length, 4);
    assert.match(lines[0], /^Póliza:\s+B8 46014535\s+Vigencia:\s+07\/Dic\/2026$/);
    assert.match(lines[1], /^Asegurado:\s+EDGAR GUZMAN$/);
    assert.match(lines[2], /^Reporte de siniestro:$/);
    assert.match(lines[3], /^Resto del país:\s+800 834 3400$/);
});
