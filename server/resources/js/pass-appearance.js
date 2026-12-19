const MAX_BACKGROUND_DATA_URL = 2_500_000;
const DATA_IMAGE_PATTERN = /^data:image\/(?:png|jpe?g|webp);base64,[a-z0-9+/=]+$/i;

const svgTexture = (markup) => `url("data:image/svg+xml,${encodeURIComponent(markup)}")`;
const rgba = (alpha) => `rgba(255,255,255,${alpha.toFixed(3)})`;
const clampOpacity = (value) => Math.min(1, Math.max(0, value));

const PASS_TEXTURES = {
    dots: {
        label: 'Puntos',
        category: 'classic',
        size: [18, 18],
        build: (opacity) => `radial-gradient(circle at 2px 2px, ${rgba(0.30 * opacity)} 1.5px, transparent 1.6px)`,
    },
    lines: {
        label: 'Líneas',
        category: 'classic',
        size: [16, 16],
        build: (opacity) => svgTexture(
            `<svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 16 16"><path d="M-4 20L20 -4" fill="none" stroke="${rgba(0.18 * opacity)}" stroke-width="1.4"/></svg>`,
        ),
    },
    grid: {
        label: 'Cuadrícula',
        category: 'classic',
        size: [24, 24],
        build: (opacity) => svgTexture(
            `<svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24"><path d="M24 0H0V24" fill="none" stroke="${rgba(0.14 * opacity)}" stroke-width="1"/></svg>`,
        ),
    },
    carbon: {
        label: 'Carbón',
        category: 'classic',
        size: [18, 18],
        build: (opacity) => svgTexture(
            `<svg xmlns="http://www.w3.org/2000/svg" width="18" height="18" viewBox="0 0 18 18"><path d="M0 0L18 18M18 0L0 18" fill="none" stroke="${rgba(0.10 * opacity)}" stroke-width="1"/></svg>`,
        ),
    },
    waves: {
        label: 'Ondas',
        category: 'classic',
        size: [80, 36],
        build: (opacity) => svgTexture(
            `<svg xmlns="http://www.w3.org/2000/svg" width="80" height="36" viewBox="0 0 80 36"><path d="M0 18C12 4 28 4 40 18S68 32 80 18" fill="none" stroke="${rgba(0.18 * opacity)}" stroke-width="1.6"/></svg>`,
        ),
    },
    grain: {
        label: 'Grano',
        category: 'classic',
        size: [160, 160],
        build: (opacity) => svgTexture(
            `<svg xmlns="http://www.w3.org/2000/svg" width="160" height="160" viewBox="0 0 160 160"><filter id="n"><feTurbulence type="fractalNoise" baseFrequency="0.9" numOctaves="2" stitchTiles="stitch"/><feColorMatrix type="saturate" values="0"/></filter><rect width="160" height="160" filter="url(#n)" opacity="${(0.16 * opacity).toFixed(3)}"/></svg>`,
        ),
    },
    hexagons: {
        label: 'Panal',
        category: 'classic',
        size: [21, 36],
        build: (opacity) => svgTexture(
            `<svg xmlns="http://www.w3.org/2000/svg" width="21" height="36" viewBox="0 0 21 36"><g fill="none" stroke="${rgba(0.16 * opacity)}" stroke-width="1"><path d="M10.5-3L21 3v12l-10.5 6L0 15V3Z"/><path d="M0 15l10.5 6v12L0 39l-10.5-6V21Z"/><path d="M21 15l10.5 6v12L21 39l-10.5-6V21Z"/></g></svg>`,
        ),
    },
    chevron: {
        label: 'Zigzag',
        category: 'classic',
        size: [24, 18],
        build: (opacity) => svgTexture(
            `<svg xmlns="http://www.w3.org/2000/svg" width="24" height="18" viewBox="0 0 24 18"><path d="M0 14L6 4l6 10 6-10 6 10" fill="none" stroke="${rgba(0.16 * opacity)}" stroke-width="1.2" stroke-linejoin="round"/></svg>`,
        ),
    },
    scales: {
        label: 'Escamas',
        category: 'classic',
        size: [24, 14],
        build: (opacity) => svgTexture(
            `<svg xmlns="http://www.w3.org/2000/svg" width="24" height="14" viewBox="0 0 24 14"><path d="M0 14A12 12 0 0 1 24 14" fill="none" stroke="${rgba(0.16 * opacity)}" stroke-width="1"/></svg>`,
        ),
    },
    leaves: {
        label: 'Hojas',
        category: 'nature',
        size: [38, 38],
        build: (opacity) => svgTexture(
            `<svg xmlns="http://www.w3.org/2000/svg" width="38" height="38" viewBox="0 0 38 38"><g fill="none" stroke="${rgba(0.20 * opacity)}" stroke-width="1.1" stroke-linecap="round" stroke-linejoin="round"><path d="M19 34V6"/><path d="M19 18c-4-2-7-5-8-9 4 1 7 3 8 6"/><path d="M19 25c4-2 7-5 8-9-4 1-7 3-8 6"/><path d="M19 12c3-2 5-4 6-7-3 1-5 2-6 4"/></g></svg>`,
        ),
    },
    flowers: {
        label: 'Flores',
        category: 'nature',
        size: [32, 32],
        build: (opacity) => svgTexture(
            `<svg xmlns="http://www.w3.org/2000/svg" width="32" height="32" viewBox="0 0 32 32"><g fill="none" stroke="${rgba(0.18 * opacity)}" stroke-width="1"><circle cx="22" cy="16" r="2.5"/><circle cx="19" cy="10.8" r="2.5"/><circle cx="13" cy="10.8" r="2.5"/><circle cx="10" cy="16" r="2.5"/><circle cx="13" cy="21.2" r="2.5"/><circle cx="19" cy="21.2" r="2.5"/><circle cx="16" cy="16" r="1.2" fill="${rgba(0.18 * opacity)}"/></g></svg>`,
        ),
    },
    paws: {
        label: 'Huellas',
        category: 'lifestyle',
        size: [26, 26],
        build: (opacity) => svgTexture(
            `<svg xmlns="http://www.w3.org/2000/svg" width="26" height="26" viewBox="0 0 26 26"><g fill="${rgba(0.18 * opacity)}"><ellipse cx="13" cy="17" rx="4.5" ry="3.5"/><circle cx="7.5" cy="11" r="1.9"/><circle cx="11.5" cy="8.5" r="1.9"/><circle cx="15" cy="8.5" r="1.9"/><circle cx="19" cy="11" r="1.9"/></g></svg>`,
        ),
    },
    stars: {
        label: 'Estrellas',
        category: 'celebration',
        size: [32, 32],
        build: (opacity) => svgTexture(
            `<svg xmlns="http://www.w3.org/2000/svg" width="32" height="32" viewBox="0 0 32 32"><path d="M16 6c0 5.5 4.5 10 10 10-5.5 0-10 4.5-10 10 0-5.5-4.5-10-10-10 5.5 0 10-4.5 10-10Z" fill="none" stroke="${rgba(0.20 * opacity)}" stroke-width="1"/><circle cx="26" cy="6" r="0.9" fill="${rgba(0.20 * opacity)}"/></svg>`,
        ),
    },
    moons: {
        label: 'Lunas',
        category: 'celebration',
        size: [34, 34],
        build: (opacity) => svgTexture(
            `<svg xmlns="http://www.w3.org/2000/svg" width="34" height="34" viewBox="0 0 34 34"><path fill-rule="evenodd" d="M4 17a13 13 0 1 0 26 0 13 13 0 1 0-26 0ZM10 15a11 11 0 1 0 22 0 11 11 0 1 0-22 0Z" fill="${rgba(0.16 * opacity)}"/><circle cx="24" cy="27" r="1.1" fill="${rgba(0.16 * opacity)}"/></svg>`,
        ),
    },
    clouds: {
        label: 'Nubes',
        category: 'lifestyle',
        size: [46, 30],
        build: (opacity) => svgTexture(
            `<svg xmlns="http://www.w3.org/2000/svg" width="46" height="30" viewBox="0 0 46 30"><path d="M9 23c-3.5 0-6-2.2-6-5s2.5-5 5.5-5c.2-4.5 3.5-7.5 7.5-7.5 3 0 5.5 1.5 6.7 4a8 8 0 0 1 4-1c4 0 7 3 7 7 3.5.2 6 2.4 6 5.2S36.5 23 33 23Z" fill="none" stroke="${rgba(0.17 * opacity)}" stroke-width="1.1" stroke-linejoin="round"/></svg>`,
        ),
    },
    coffee: {
        label: 'Café',
        category: 'lifestyle',
        size: [36, 36],
        build: (opacity) => svgTexture(
            `<svg xmlns="http://www.w3.org/2000/svg" width="36" height="36" viewBox="0 0 36 36"><g fill="none" stroke="${rgba(0.18 * opacity)}" stroke-width="1" stroke-linecap="round" stroke-linejoin="round"><path d="M9 13h16v9a6 6 0 0 1-6 6h-4a6 6 0 0 1-6-6Z"/><path d="M25 16h3a3.5 3.5 0 0 1 0 7h-3"/><path d="M14 9c-2-2 2-4 0-6M20 9c-2-2 2-4 0-6"/><path d="M7 32h22"/></g></svg>`,
        ),
    },
    music: {
        label: 'Música',
        category: 'lifestyle',
        size: [32, 32],
        build: (opacity) => svgTexture(
            `<svg xmlns="http://www.w3.org/2000/svg" width="32" height="32" viewBox="0 0 32 32"><g fill="${rgba(0.20 * opacity)}" stroke="${rgba(0.20 * opacity)}" stroke-width="1"><ellipse cx="9" cy="24" rx="3" ry="2.2" transform="rotate(-20 9 24)"/><ellipse cx="21" cy="22" rx="3" ry="2.2" transform="rotate(-20 21 22)"/><path d="M12 24V10l12-3v14" fill="none"/><path d="M12 10l12-3" fill="none" stroke-width="1.8"/></g></svg>`,
        ),
    },
    travel: {
        label: 'Viajes',
        category: 'lifestyle',
        size: [38, 38],
        build: (opacity) => svgTexture(
            `<svg xmlns="http://www.w3.org/2000/svg" width="38" height="38" viewBox="0 0 38 38"><g fill="none" stroke="${rgba(0.18 * opacity)}" stroke-width="1.1" stroke-linecap="round" stroke-linejoin="round"><path d="M6 24L32 8l-9 22-4-8Z"/><path d="M19 22L32 8"/></g><circle cx="6" cy="25" r="1" fill="${rgba(0.18 * opacity)}"/></svg>`,
        ),
    },
    confetti: {
        label: 'Confeti',
        category: 'celebration',
        size: [26, 26],
        build: (opacity) => svgTexture(
            `<svg xmlns="http://www.w3.org/2000/svg" width="26" height="26" viewBox="0 0 26 26"><g stroke="${rgba(0.20 * opacity)}" stroke-width="1" stroke-linecap="round"><path d="M6 8v4M4 10h4"/><path d="M18 16l3 3"/><path d="M19 6h4"/></g><circle cx="8" cy="19" r="1" fill="${rgba(0.20 * opacity)}"/></svg>`,
        ),
    },
    hearts: {
        label: 'Corazones',
        category: 'lifestyle',
        size: [24, 24],
        build: (opacity) => svgTexture(
            `<svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24"><path d="M12 20c-5-3-8-6-8-10a4 4 0 0 1 8-1 4 4 0 0 1 8 1c0 4-3 7-8 10Z" fill="none" stroke="${rgba(0.19 * opacity)}" stroke-width="1.1" stroke-linejoin="round"/></svg>`,
        ),
    },
    seigaiha: {
        label: 'Seigaiha',
        category: 'classic',
        size: [32, 20],
        build: (opacity) => svgTexture(
            `<svg xmlns="http://www.w3.org/2000/svg" width="32" height="20" viewBox="0 0 32 20"><g fill="none" stroke="${rgba(0.17 * opacity)}" stroke-width="1"><path d="M0 20a16 16 0 0 1 32 0"/><path d="M5 20a11 11 0 0 1 22 0"/><path d="M10 20a6 6 0 0 1 12 0"/></g></svg>`,
        ),
    },
    bamboo: {
        label: 'Bambú',
        category: 'nature',
        size: [28, 48],
        build: (opacity) => svgTexture(
            `<svg xmlns="http://www.w3.org/2000/svg" width="28" height="48" viewBox="0 0 28 48"><g fill="none" stroke="${rgba(0.17 * opacity)}" stroke-width="1.1" stroke-linecap="round"><path d="M8 0v48"/><path d="M20 0v48"/><path d="M5 12h6M5 30h6M5 44h6"/><path d="M17 6h6M17 22h6M17 38h6"/><path d="M13 19c3-2 4-5 3-8-2 2-4 4-3 8Z"/><path d="M15 35c-3-2-4-5-3-8 2 2 4 4 3 8Z"/></g></svg>`,
        ),
    },
    cactus: {
        label: 'Cactus',
        category: 'nature',
        size: [36, 36],
        build: (opacity) => svgTexture(
            `<svg xmlns="http://www.w3.org/2000/svg" width="36" height="36" viewBox="0 0 36 36"><g fill="none" stroke="${rgba(0.18 * opacity)}" stroke-width="1.1" stroke-linecap="round" stroke-linejoin="round"><path d="M15 32V15a3 3 0 0 1 6 0v17"/><path d="M15 23h-3a3 3 0 0 1-3-3v-5"/><path d="M21 19h3a3 3 0 0 0 3-3v-4"/><path d="M12 32h12"/><path d="M8 34h20"/></g></svg>`,
        ),
    },
    topo: {
        label: 'Topografía',
        category: 'nature',
        size: [64, 48],
        build: (opacity) => svgTexture(
            `<svg xmlns="http://www.w3.org/2000/svg" width="64" height="48" viewBox="0 0 64 48"><g fill="none" stroke="${rgba(0.17 * opacity)}" stroke-width="1"><path d="M32 5c15 0 25 8 25 19s-10 19-25 19S7 35 7 24 17 5 32 5Z"/><path d="M32 12c10 0 16 5 16 12s-6 12-16 12-16-5-16-12 6-12 16-12Z"/><path d="M32 19c5 0 8 2 8 5s-3 5-8 5-8-2-8-5 3-5 8-5Z"/><path d="M0 24c4-3 8-3 12 0"/><path d="M52 24c4-3 8-3 12 0"/></g></svg>`,
        ),
    },
    deco: {
        label: 'Art Déco',
        category: 'modern',
        size: [32, 32],
        build: (opacity) => svgTexture(
            `<svg xmlns="http://www.w3.org/2000/svg" width="32" height="32" viewBox="0 0 32 32"><g fill="none" stroke="${rgba(0.16 * opacity)}" stroke-width="1"><path d="M0 16h32"/><path d="M0 32h32"/><path d="M2 32a14 14 0 0 1 28 0"/><path d="M7 32a9 9 0 0 1 18 0"/><path d="M12 32a4 4 0 0 1 8 0"/></g></svg>`,
        ),
    },
    terrazzo: {
        label: 'Terrazo',
        category: 'modern',
        size: [44, 44],
        build: (opacity) => svgTexture(
            `<svg xmlns="http://www.w3.org/2000/svg" width="44" height="44" viewBox="0 0 44 44"><g fill="${rgba(0.18 * opacity)}"><path d="M7 9l5-2 2 5-4 3-4-4z"/><circle cx="30" cy="10" r="2.2"/><path d="M35 23l5 2-1 5-5-1z"/><circle cx="15" cy="30" r="1.9"/><path d="M24 37l4-3 4 4-3 3z"/><circle cx="7" cy="39" r="1.5"/><circle cx="38" cy="38" r="1.4"/><path d="M18 18l3-2 3 3-2 3z" opacity="0.7"/></g></svg>`,
        ),
    },
    circuit: {
        label: 'Circuito',
        category: 'modern',
        size: [40, 40],
        build: (opacity) => svgTexture(
            `<svg xmlns="http://www.w3.org/2000/svg" width="40" height="40" viewBox="0 0 40 40"><g fill="none" stroke="${rgba(0.17 * opacity)}" stroke-width="1.1" stroke-linecap="round" stroke-linejoin="round"><path d="M0 8h10l4 4h10"/><path d="M32 0v10l4 4v10"/><path d="M8 40V30l6-6h10"/><path d="M40 26h-8"/><path d="M20 24v10"/><path d="M0 32h8"/><path d="M24 14h8l4 4"/></g><g fill="${rgba(0.18 * opacity)}"><circle cx="24" cy="12" r="1.7"/><circle cx="24" cy="34" r="1.7"/><circle cx="32" cy="26" r="1.7"/><circle cx="8" cy="32" r="1.7"/><circle cx="32" cy="14" r="1.5"/></g></svg>`,
        ),
    },
    fireworks: {
        label: 'Fuegos artificiales',
        category: 'celebration',
        size: [44, 44],
        build: (opacity) => svgTexture(
            `<svg xmlns="http://www.w3.org/2000/svg" width="44" height="44" viewBox="0 0 44 44"><g fill="none" stroke="${rgba(0.19 * opacity)}" stroke-width="1.1" stroke-linecap="round"><path d="M22 22V7M22 22l10-10M22 22h14M22 22l10 10M22 22v14M22 22L12 32M22 22H8M22 22L12 12"/></g><g fill="${rgba(0.19 * opacity)}"><circle cx="22" cy="22" r="1.5"/><circle cx="37" cy="7" r="1"/><circle cx="7" cy="7" r="1"/><circle cx="37" cy="37" r="1"/><circle cx="7" cy="37" r="1"/></g></svg>`,
        ),
    },
};

const TEXTURE_CATEGORIES = [
    { id: 'classic', label: 'Clásicos' },
    { id: 'nature', label: 'Naturaleza' },
    { id: 'modern', label: 'Modernos' },
    { id: 'celebration', label: 'Celebración' },
    { id: 'lifestyle', label: 'Vida diaria' },
];

const TEXTURE_SIZE_OPTIONS = [
    { value: 'sm', label: 'Pequeña' },
    { value: 'md', label: 'Mediana' },
    { value: 'lg', label: 'Grande' },
];

const REPEAT_OPTIONS = [
    { value: 'repeat', label: 'Repetir' },
    { value: 'repeat-x', label: 'Horizontal' },
    { value: 'repeat-y', label: 'Vertical' },
    { value: 'no-repeat', label: 'Sin repetir' },
];

const IMAGE_SIZE_OPTIONS = [
    { value: 'cover', label: 'Cubrir' },
    { value: 'contain', label: 'Contener' },
    { value: '50%', label: '50%' },
    { value: '100%', label: '100%' },
    { value: '200%', label: '200%' },
];

const TEXTURE_SIZE_FACTORS = {
    sm: 0.72,
    md: 1,
    lg: 1.55,
};

const DEFAULT_APPEARANCE = {
    texture: 'none',
    textureSize: 'md',
    textureRepeat: 'repeat',
    textureOpacity: 100,
    image: null,
    imageSize: 'cover',
    imageRepeat: 'no-repeat',
    imageShade: 30,
};

function normalizeAppearance(source) {
    const raw = source && typeof source === 'object' ? source : {};
    const texture = raw.texture === 'none' || Object.hasOwn(PASS_TEXTURES, raw.texture)
        ? raw.texture
        : 'none';
    const textureSize = TEXTURE_SIZE_OPTIONS.some((option) => option.value === raw.textureSize)
        ? raw.textureSize
        : DEFAULT_APPEARANCE.textureSize;
    const textureRepeat = REPEAT_OPTIONS.some((option) => option.value === raw.textureRepeat)
        ? raw.textureRepeat
        : DEFAULT_APPEARANCE.textureRepeat;
    const textureOpacity = Number.isFinite(Number(raw.textureOpacity))
        ? Math.min(100, Math.max(0, Math.round(Number(raw.textureOpacity))))
        : DEFAULT_APPEARANCE.textureOpacity;
    const image = typeof raw.image === 'string'
        && raw.image.length <= MAX_BACKGROUND_DATA_URL
        && DATA_IMAGE_PATTERN.test(raw.image)
        ? raw.image
        : null;
    const imageSize = IMAGE_SIZE_OPTIONS.some((option) => option.value === raw.imageSize)
        ? raw.imageSize
        : DEFAULT_APPEARANCE.imageSize;
    const imageRepeat = REPEAT_OPTIONS.some((option) => option.value === raw.imageRepeat)
        ? raw.imageRepeat
        : DEFAULT_APPEARANCE.imageRepeat;
    const imageShade = Number.isFinite(Number(raw.imageShade))
        ? Math.min(70, Math.max(0, Math.round(Number(raw.imageShade))))
        : DEFAULT_APPEARANCE.imageShade;

    return {
        texture,
        textureSize,
        textureRepeat,
        textureOpacity,
        image,
        imageSize,
        imageRepeat,
        imageShade,
    };
}

function textureImage(texture, opacity) {
    if (!texture) {
        return 'none';
    }

    return texture.build(clampOpacity(opacity / 100));
}

function applyAppearance(node, source) {
    const appearance = normalizeAppearance(source);
    const texture = PASS_TEXTURES[appearance.texture];

    if (texture) {
        const factor = TEXTURE_SIZE_FACTORS[appearance.textureSize] || 1;
        node.style.setProperty('--pass-texture', textureImage(texture, appearance.textureOpacity));
        node.style.setProperty(
            '--pass-texture-size',
            `${Math.round(texture.size[0] * factor)}px ${Math.round(texture.size[1] * factor)}px`,
        );
        node.style.setProperty('--pass-texture-repeat', appearance.textureRepeat);
    } else {
        node.style.removeProperty('--pass-texture');
        node.style.removeProperty('--pass-texture-size');
        node.style.removeProperty('--pass-texture-repeat');
    }

    if (appearance.image) {
        const alpha = (appearance.imageShade / 100).toFixed(2);
        node.style.setProperty('--pass-image', `url("${appearance.image}")`);
        node.style.setProperty('--pass-image-size', appearance.imageSize);
        node.style.setProperty('--pass-image-repeat', appearance.imageRepeat);
        node.style.setProperty(
            '--pass-image-shade',
            `linear-gradient(rgb(0 0 0 / ${alpha}), rgb(0 0 0 / ${alpha}))`,
        );
    } else {
        node.style.removeProperty('--pass-image');
        node.style.removeProperty('--pass-image-size');
        node.style.removeProperty('--pass-image-repeat');
        node.style.removeProperty('--pass-image-shade');
    }
}

export {
    applyAppearance,
    DEFAULT_APPEARANCE,
    IMAGE_SIZE_OPTIONS,
    MAX_BACKGROUND_DATA_URL,
    normalizeAppearance,
    PASS_TEXTURES,
    REPEAT_OPTIONS,
    TEXTURE_CATEGORIES,
    TEXTURE_SIZE_FACTORS,
    TEXTURE_SIZE_OPTIONS,
    textureImage,
};
