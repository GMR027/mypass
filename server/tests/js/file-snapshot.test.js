import test from 'node:test';
import assert from 'node:assert/strict';
import {
    friendlyFileError,
    isMissingFileError,
    snapshotFile,
} from '../../resources/js/file-snapshot.js';

test('snapshots file bytes into a stable in-memory file', async () => {
    let reads = 0;
    const original = {
        name: 'poliza.pdf',
        type: 'application/pdf',
        lastModified: 123456,
        size: 6,
        async arrayBuffer() {
            reads += 1;
            if (reads > 1) {
                throw Object.assign(new Error('A requested file or directory could not be found at the time an operation was processed.'), {
                    name: 'NotFoundError',
                });
            }
            return new TextEncoder().encode('poliza').buffer;
        },
    };

    const snapshot = await snapshotFile(original);

    assert.equal(snapshot.name, 'poliza.pdf');
    assert.equal(snapshot.type, 'application/pdf');
    assert.equal(snapshot.size, 6);
    assert.equal(await snapshot.text(), 'poliza');
});

test('recognizes missing file errors from Chromium', () => {
    const error = Object.assign(
        new Error('A requested file or directory could not be found at the time an operation was processed.'),
        { name: 'NotFoundError' },
    );

    assert.equal(isMissingFileError(error), true);
    assert.equal(isMissingFileError(new Error('other')), false);
});

test('returns a friendly translated message for missing files', () => {
    const t = (key) => `[${key}]`;
    const error = Object.assign(new Error('raw browser error'), { name: 'NotFoundError' });

    assert.equal(
        friendlyFileError(t, error),
        '[El archivo seleccionado ya no está disponible. Vuelve a elegirlo.]',
    );
    assert.equal(friendlyFileError(t, new Error('otro error')), 'otro error');
});
