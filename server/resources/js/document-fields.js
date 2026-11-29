const MONTHS = {
    ENE: 1, ENERO: 1, JAN: 1, JANUARY: 1,
    FEB: 2, FEBRERO: 2, FEBRUARY: 2,
    MAR: 3, MARZO: 3, MARCH: 3,
    ABR: 4, ABRIL: 4, APR: 4, APRIL: 4,
    MAY: 5, MAYO: 5,
    JUN: 6, JUNIO: 6, JUNE: 6,
    JUL: 7, JULIO: 7, JULY: 7,
    AGO: 8, AGOSTO: 8, AUG: 8, AUGUST: 8,
    SEP: 9, SEPT: 9, SET: 9, SEPTIEMBRE: 9, SEPTEMBER: 9,
    OCT: 10, OCTUBRE: 10, OCTOBER: 10,
    NOV: 11, NOVIEMBRE: 11, NOVEMBER: 11,
    DIC: 12, DICIEMBRE: 12, DEC: 12, DECEMBER: 12,
};

const PROVIDERS = [
    { name: 'GNP', aliases: ['GNP', 'GRUPO NACIONAL PROVINCIAL'] },
    { name: 'MAPFRE', aliases: ['MAPFRE'] },
    { name: 'AXA', aliases: ['AXA'] },
    { name: 'Quálitas', aliases: ['QUALITAS', 'QUÁLITAS'] },
    { name: 'HDI', aliases: ['HDI'] },
    { name: 'Zurich', aliases: ['ZURICH', 'ZÜRICH'] },
    { name: 'MetLife', aliases: ['METLIFE'] },
    { name: 'Allianz', aliases: ['ALLIANZ'] },
    { name: 'Generali', aliases: ['GENERALI'] },
    { name: 'Inbursa', aliases: ['INBURSA'] },
    { name: 'Banorte', aliases: ['BANORTE'] },
    { name: 'BBVA', aliases: ['BBVA'] },
    { name: 'Santander', aliases: ['SANTANDER'] },
    { name: 'Sura', aliases: ['SURA', 'SEGUROS SURA'] },
    { name: 'ABA', aliases: ['ABA SEGUROS', 'ABA'] },
    { name: 'Chubb', aliases: ['CHUBB'] },
    { name: 'Sompo', aliases: ['SOMPO'] },
    { name: 'Tokio Marine', aliases: ['TOKIO MARINE'] },
    { name: 'Seguros Monterrey', aliases: ['SEGUROS MONTERREY', 'MONTERREY NEW YORK LIFE'] },
    { name: 'New York Life', aliases: ['NEW YORK LIFE'] },
    { name: 'Principal', aliases: ['PRINCIPAL'] },
    { name: 'Skandia', aliases: ['SKANDIA'] },
    { name: 'Pan American Life', aliases: ['PAN AMERICAN LIFE', 'PANAMERICAN LIFE'] },
    { name: 'General de Seguros', aliases: ['GENERAL DE SEGUROS'] },
    { name: 'La Latinoamericana', aliases: ['LA LATINOAMERICANA', 'LATINOAMERICANA'] },
    { name: 'Seguros Atlas', aliases: ['SEGUROS ATLAS', 'ATLAS'] },
];

export function normalizeText(value) {
    return String(value ?? '')
        .replace(/\r/g, '\n')
        .normalize('NFD')
        .replace(/[\u0300-\u036f]/g, '')
        .toUpperCase();
}

export function normalizeLine(value) {
    return normalizeText(value)
        .replace(/[ \t]+/g, ' ')
        .trim();
}

export function textLines(text) {
    return String(text ?? '')
        .replace(/\r/g, '\n')
        .split('\n')
        .map((line) => line.trim())
        .filter(Boolean);
}

function isoDate(year, month, day) {
    let fullYear = Number(year);
    if (!Number.isFinite(fullYear)) {
        return '';
    }
    if (fullYear < 100) {
        fullYear += fullYear > 70 ? 1900 : 2000;
    }
    const monthNumber = Number(month);
    const dayNumber = Number(day);
    if (monthNumber < 1 || monthNumber > 12 || dayNumber < 1 || dayNumber > 31) {
        return '';
    }
    const date = new Date(Date.UTC(fullYear, monthNumber - 1, dayNumber));
    if (
        date.getUTCFullYear() !== fullYear
        || date.getUTCMonth() + 1 !== monthNumber
        || date.getUTCDate() !== dayNumber
    ) {
        return '';
    }
    return `${fullYear}-${String(monthNumber).padStart(2, '0')}-${String(dayNumber).padStart(2, '0')}`;
}

function monthNumber(value) {
    return MONTHS[normalizeText(value).replace(/\./g, '').trim()] || 0;
}

export function datesIn(value) {
    const text = normalizeText(value);
    if (!text) {
        return [];
    }

    const results = [];
    const taken = [];
    const push = (index, iso) => {
        if (!iso || taken.some(([start, end]) => index >= start && index < end)) {
            return;
        }
        results.push({ index, iso });
        taken.push([index, index + iso.length]);
    };

    const patterns = [
        {
            regex: /\b(\d{4})[\s/.-]+(\d{1,2})[\s/.-]+(\d{1,2})\b/g,
            build: (match) => isoDate(match[1], match[2], match[3]),
        },
        {
            regex: /\b(\d{1,2})[\s/.-]+([A-Z]{3,9})[\s/.-]+(\d{2,4})\b/g,
            build: (match) => isoDate(match[3], monthNumber(match[2]), match[1]),
        },
        {
            regex: /\b([A-Z]{3,9})[\s/.-]+(\d{1,2}),?[\s/.-]+(\d{2,4})\b/g,
            build: (match) => isoDate(match[3], monthNumber(match[1]), match[2]),
        },
        {
            regex: /\b(\d{1,2})[\s/.-]+(\d{1,2})[\s/.-]+(\d{2,4})\b/g,
            build: (match) => isoDate(match[3], match[2], match[1]),
        },
    ];

    for (const pattern of patterns) {
        for (const match of text.matchAll(pattern.regex)) {
            push(match.index || 0, pattern.build(match));
        }
    }

    return results.sort((a, b) => a.index - b.index).map((entry) => entry.iso);
}

export function parseDate(value) {
    return datesIn(value)[0] || '';
}

export function parseDateRange(value) {
    const dates = datesIn(value);
    return {
        start: dates[0] || '',
        end: dates[1] || '',
    };
}

export function digitsOnly(value) {
    return String(value ?? '').replace(/\D/g, '');
}

export function phonesIn(value) {
    const text = String(value ?? '');
    const matches = text.matchAll(/(?:\+?\d{1,3}[\s.-]?)?(?:\(\d{2,4}\)[\s.-]?)?\d{2,4}[\s.-]?\d{3,4}[\s.-]?\d{2,4}/g);
    const phones = [];
    for (const match of matches) {
        const raw = match[0].trim();
        const digits = digitsOnly(raw);
        if (digits.length < 10 || digits.length > 15) {
            continue;
        }
        if (/^\d{4}[-/.]\d{1,2}[-/.]\d{1,2}$/.test(raw)) {
            continue;
        }
        phones.push(raw.replace(/\s+/g, ' ').trim());
    }
    return phones;
}

export function parsePhone(value) {
    return phonesIn(value)[0] || '';
}

export function parseEmail(value) {
    const match = String(value ?? '').match(/[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}/i);
    return match ? match[0].toLowerCase() : '';
}

export function parseWebsite(value) {
    const text = String(value ?? '');
    const explicit = text.match(/(?:https?:\/\/|www\.)[^\s<>"')]+/i);
    if (explicit) {
        return explicit[0].replace(/[.,;]+$/, '');
    }
    const domain = text.match(/(?<!@)\b(?:[a-z0-9-]+\.)+(?:com\.mx|com|mx|net|org|gob\.mx|edu\.mx)\b/i);
    return domain ? domain[0].replace(/[.,;]+$/, '') : '';
}

export function currencyFrom(value) {
    const text = normalizeText(value);
    if (/\b(USD|DLS|DOLARES|U\.S\.)\b/.test(text)) {
        return 'USD';
    }
    if (/\bEUR\b|EUROS/.test(text)) {
        return 'EUR';
    }
    if (/\bMXN\b|M\.N\.|PESOS|MONEDA NACIONAL/.test(text)) {
        return 'MXN';
    }
    return '';
}

export function paymentFrequencyFrom(value) {
    const text = normalizeText(value);
    if (/\bMENSUAL\b/.test(text)) {
        return 'monthly';
    }
    if (/\bTRIMESTRAL\b/.test(text)) {
        return 'quarterly';
    }
    if (/\bSEMESTRAL\b/.test(text)) {
        return 'semiannual';
    }
    if (/\bANUAL\b|\bANUALIDAD\b/.test(text)) {
        return 'annual';
    }
    if (/\bUNICO\b|\bCONTADO\b|\bPAGO UNICO\b/.test(text)) {
        return 'single';
    }
    return '';
}

export function matchProvider(text) {
    const normalized = normalizeText(text);
    let best = null;
    for (const provider of PROVIDERS) {
        for (const alias of provider.aliases) {
            const normalizedAlias = normalizeText(alias);
            const regex = new RegExp(`(^|[^A-Z0-9])${normalizedAlias.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}([^A-Z0-9]|$)`);
            if (regex.test(normalized) && (!best || normalizedAlias.length > best.length)) {
                best = { name: provider.name, length: normalizedAlias.length };
            }
        }
    }
    return best?.name || '';
}

function cleanValue(value) {
    return String(value ?? '')
        .replace(/^[\s:;,\-–—]+/, '')
        .replace(/[\s:;,\-–—]+$/, '')
        .replace(/\s{2,}/g, ' ')
        .trim();
}

function valueAfterColon(raw) {
    const index = raw.lastIndexOf(':');
    if (index === -1 || index === raw.length - 1) {
        return '';
    }
    return cleanValue(raw.slice(index + 1));
}

function valueAfterCells(raw, label) {
    const cells = raw.split(/\s{2,}/).map((cell) => cell.trim()).filter(Boolean);
    if (cells.length < 2) {
        return '';
    }
    const normalizedLabel = normalizeLine(label);
    const index = cells.findIndex((cell) => normalizeLine(cell).includes(normalizedLabel));
    if (index === -1 || index >= cells.length - 1) {
        return '';
    }
    return cleanValue(cells.slice(index + 1).join(' '));
}

function looksLikeOnlyLabel(value) {
    const normalized = normalizeLine(value);
    return normalized.endsWith(':')
        || /^(NOMBRE|DOMICILIO|DIRECCION|RFC|CURP|TEL|TELEFONO|CORREO|FECHA|VIGENCIA|POLIZA|CERTIFICADO|AGENTE|PRIMA|SUMA|DEDUCIBLE|COASEGURO)$/.test(normalized);
}

function isTableHeader(value) {
    const normalized = normalizeLine(value);
    if (/\d/.test(normalized)) {
        return false;
    }
    const headerWords = [
        'COBERTURAS', 'LIMITE MAXIMO', 'DEDUCIBLES', 'PRIMA', 'SUMA ASEGURADA',
        'BENEFICIO MAXIMO', 'DEDUCIBLE', 'COASEGURO',
    ];
    return headerWords.filter((word) => normalized.includes(word)).length >= 2;
}

export function cleanExtractedValue(value) {
    const text = cleanValue(value);
    const colon = text.indexOf(':');
    if (colon > 0 && colon < 40) {
        return cleanValue(text.slice(colon + 1));
    }
    return text;
}

export function findLabeledValue(lines, labels, options = {}) {
    const normalizedLabels = labels.map(normalizeLine).filter(Boolean);
    for (let index = 0; index < lines.length; index += 1) {
        const raw = lines[index];
        const normalized = normalizeLine(raw);
        for (const label of normalizedLabels) {
            if (!normalized.includes(label)) {
                continue;
            }
            const sameLine = valueAfterColon(raw) || valueAfterCells(raw, label);
            if (sameLine && !looksLikeOnlyLabel(sameLine)) {
                return cleanExtractedValue(sameLine);
            }
            if (options.allowNextLine === false || isTableHeader(raw)) {
                continue;
            }
            const maxNextLines = options.maxNextLines ?? 2;
            for (let next = index + 1; next <= index + maxNextLines && next < lines.length; next += 1) {
                const candidate = lines[next].trim();
                if (!candidate || looksLikeOnlyLabel(candidate) || isTableHeader(candidate)) {
                    continue;
                }
                if (options.reject?.(candidate)) {
                    continue;
                }
                return cleanExtractedValue(candidate);
            }
        }
    }
    return '';
}

export function findDateNearLabels(lines, labels, options = {}) {
    const normalizedLabels = labels.map(normalizeLine).filter(Boolean);
    for (let index = 0; index < lines.length; index += 1) {
        const normalized = normalizeLine(lines[index]);
        if (!normalizedLabels.some((label) => normalized.includes(label))) {
            continue;
        }
        const sameLine = parseDateRange(lines[index]);
        if (sameLine.start) {
            return sameLine;
        }
        const maxNextLines = options.maxNextLines ?? 2;
        for (let next = index + 1; next <= index + maxNextLines && next < lines.length; next += 1) {
            const range = parseDateRange(lines[next]);
            if (range.start) {
                return range;
            }
        }
    }
    return { start: '', end: '' };
}

function looksLikeAmount(value) {
    if (!/\d/.test(value)) {
        return false;
    }
    if (/\d{1,2}:\d{2}/.test(value)) {
        return false;
    }
    if (/\b(VIGENCIA|HRS|HORAS|DESDE|HASTA)\b/.test(normalizeLine(value))) {
        return false;
    }
    return !/^\d{1,2}[/.-]\d{1,2}[/.-]\d{2,4}$/.test(value.trim());
}

export function findAmountNearLabels(lines, labels, options = {}) {
    const normalizedLabels = labels.map(normalizeLine).filter(Boolean);
    for (let index = 0; index < lines.length; index += 1) {
        const raw = lines[index];
        const normalized = normalizeLine(raw);
        for (const label of normalizedLabels) {
            if (!normalized.includes(label)) {
                continue;
            }
            const sameLine = valueAfterColon(raw) || valueAfterCells(raw, label);
            if (sameLine && looksLikeAmount(sameLine)) {
                return cleanExtractedValue(sameLine);
            }
            if (isTableHeader(raw)) {
                continue;
            }
            const maxNextLines = options.maxNextLines ?? 2;
            for (let next = index + 1; next <= index + maxNextLines && next < lines.length; next += 1) {
                const candidate = lines[next].trim();
                if (looksLikeAmount(candidate) && !isTableHeader(candidate)) {
                    return cleanExtractedValue(candidate);
                }
            }
        }
    }
    return '';
}

export function findPhoneNearLabels(lines, labels, options = {}) {
    const normalizedLabels = labels.map(normalizeLine).filter(Boolean);
    const collected = [];
    for (let index = 0; index < lines.length; index += 1) {
        const normalized = normalizeLine(lines[index]);
        if (!normalizedLabels.some((label) => normalized.includes(label))) {
            continue;
        }
        for (let offset = 0; offset <= (options.window ?? 2); offset += 1) {
            const line = lines[index + offset];
            if (!line) {
                continue;
            }
            collected.push(...phonesIn(line));
        }
    }
    if (collected.length === 0) {
        return '';
    }
    if (options.prefer800) {
        return collected.find((phone) => digitsOnly(phone).startsWith('800')) || collected[0];
    }
    return collected[0];
}

export function cleanFieldValue(value) {
    return cleanValue(value);
}

export function confidenceFor(values) {
    const filled = values.filter((value) => String(value ?? '').trim().length > 0).length;
    if (filled === 0) {
        return 0;
    }
    return Math.min(0.92, 0.18 + filled * 0.055);
}
