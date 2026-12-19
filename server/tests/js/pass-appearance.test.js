import test from 'node:test';
import assert from 'node:assert/strict';
import {
    normalizeAppearance,
    PASS_TEXTURES,
    TEXTURE_CATEGORIES,
    textureImage,
} from '../../resources/js/pass-appearance.js';

test('exposes the full 28 texture catalog with valid categories', () => {
    assert.equal(Object.keys(PASS_TEXTURES).length, 28);
    for (const id of [
        'deco', 'terrazzo', 'topo', 'circuit', 'bamboo', 'cactus', 'seigaiha', 'fireworks',
    ]) {
        assert.ok(PASS_TEXTURES[id], `missing texture ${id}`);
    }
    for (const texture of Object.values(PASS_TEXTURES)) {
        assert.ok(TEXTURE_CATEGORIES.some((category) => category.id === texture.category));
    }
});

test('keeps every catalog texture when normalizing an appearance', () => {
    for (const [id, texture] of Object.entries(PASS_TEXTURES)) {
        const appearance = normalizeAppearance({ texture: id });

        assert.equal(appearance.texture, id);
        assert.ok(Array.isArray(texture.size));
        assert.equal(texture.size.length, 2);
        assert.ok(texture.size[0] > 0);
        assert.ok(texture.size[1] > 0);
    }
});

test('builds a repeatable background image for every texture', () => {
    for (const texture of Object.values(PASS_TEXTURES)) {
        const image = textureImage(texture, 100);

        assert.equal(typeof image, 'string');
        assert.ok(image.length > 20);
        assert.ok(image !== 'none');
    }
});

test('falls back to no texture for unknown ids', () => {
    assert.equal(normalizeAppearance({ texture: 'not-a-texture' }).texture, 'none');
});
