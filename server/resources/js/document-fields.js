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
    {
        name: 'Compañía Mexicana de Seguros',
        aliases: ['COMPAÑÍA MEXICANA DE SEGUROS', 'COMPANIA MEXICANA DE SEGUROS', 'MEXICANA DE SEGUROS'],
    },
    { name: 'Thona Seguros', aliases: ['THONA SEGUROS', 'THONA'] },
    { name: 'Seguros Mundial', aliases: ['SEGUROS MUNDIAL', 'MUNDIAL'] },
    {
        name: 'ANA Seguros',
        aliases: [
            'A.N.A. COMPAÑÍA DE SEGUROS', 'A.N.A. COMPANIA DE SEGUROS',
            'ANA COMPAÑÍA DE SEGUROS', 'ANA COMPANIA DE SEGUROS',
            'A.N.A. SEGUROS', 'ANA SEGUROS', 'A.N.A.', 'ANA',
        ],
    },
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

function escapeRegex(value) {
    return String(value).replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}

const FIELD_LABEL_NAMES = [
    'VIGENCIA', 'INCISO', 'ENDOSO', 'ASEGURADO', 'PAQUETE', 'PROPIETARIO/CONTRATANTE',
    'PROPIETARIO', 'CONTRATANTE', 'DOMICILIO', 'C.P.', 'TELEFONO', 'R.F.C.', 'RFC',
    'REFERENCIA', 'CONDUCTO', 'FECHA DE EMISION', 'POLIZA ANTERIOR', 'CLAVE INTERNA DEL AGENTE',
    'DESCRIPCION DEL VEHICULO', 'MODELO', 'MARCA', 'CAPACIDAD', 'MOTOR', 'SERVICIO', 'PLACAS',
    'PLACA', 'USO', 'INSPECCION VEHICULAR REQUERIDA', 'CLAVE VEHICULAR', 'TIPO', 'CLAVE',
    'CARGA', 'NO.MOTOR', 'COLOR', 'SERIE', 'VIN', 'PLAZO DE PAGO', 'PAGUE ANTES DE',
    'FECHA LIMITE DE PAGO', 'CANAL DE VENTA', 'AGENTE', 'TEL', 'CORREO', 'EMAIL',
    'NOMBRE DEL AGENTE', 'NOMBRE DEL ASEGURADO', 'NOMBRE DEL CONTRATANTE', 'CLIENTE',
    'NO.CLIENTE', 'NO. CLIENTE', 'NO. DE CLIENTE', 'FECHA DE EXPEDICION', 'DESDE', 'HASTA', 'POLIZA',
    'NO. DE POLIZA', 'INCISO NO.', 'NO. INCISO', 'NO. DE ENDOSO', 'RECIBO', 'EDAD', 'SEXO', 'DURACION',
    'SOLICITUD', 'PLAZO DE PAGO', 'NO. DE POLIZA', 'NUMERO DE POLIZA', 'MONEDA', 'FORMA DE PAGO', 'FRECUENCIA DE PAGO',
    'PRIMA NETA', 'PRIMA TOTAL', 'GASTOS', 'I.V.A.', 'IVA', 'RECARGOS', 'BONIFICACION',
    'PAGOS SUBSECUENTES', 'INICIAL', 'SUBSECUENTE', 'DEDUCIBLE', 'COASEGURO',
    'TOPE DE COASEGURO', 'SUMA ASEGURADA', 'COBERTURA', 'PLAN', 'PRODUCTO',
    'FECHA DE NACIMIENTO', 'NOMBRE', 'DIRECCION', 'CURP', 'TIPO DE SANGRE', 'GRUPO SANGUINEO',
    'ALERGIAS', 'DIAGNOSTICO', 'MEDICO TRATANTE', 'OBSERVACIONES', 'NOTAS', 'TITULAR',
    'PACIENTE', 'ASEGURADORA', 'BENEFICIARIO', 'BENEFICIARIOS', 'DESTINO', 'PASAJEROS',
    'MASCOTA', 'RAZA', 'ESPECIE', 'CILINDRAJE', 'FECHA DE INICIO', 'FECHA DE FIN',
    'INICIO DE COBERTURA', 'TERMINO DE COBERTURA', 'FIN DE COBERTURA', 'IMPORTE POR PAGAR',
    'PRIMA TOTAL ANUAL', 'PRIMA NETA ANUAL', 'TOTAL POLIZA', 'SUBRAMO', 'TIPO DE POLIZA', 'FOLIO DE COTIZACION', 'METODO DE PAGO',
    'POBLACION', 'GENERO', 'OCUPANTES', 'PROCEDENCIA', 'CIRCULA EN', 'SITUACION DEL RIESGO',
    'ACTIVIDAD', 'TOMADOR', 'ASEGURADOR', 'MEDIADOR', 'TIPO MEDIADOR', 'TELF. MEDIADOR',
    'FAX MEDIADOR', 'NO. POLIZA', 'CORREO ELECTRONICO', 'FECHA DE EXPEDICION', 'FECHA DE EMISION',
    'CONDUCTOR HABITUAL', 'BENEFICIARIO PREFERENTE',
];

const FIELD_LABEL_PATTERN = new RegExp(
    `(?:^|\\s)(?:${FIELD_LABEL_NAMES
        .map((label) => escapeRegex(normalizeText(label)).replace(/\s+/g, '\\s+'))
        .sort((a, b) => b.length - a.length)
        .join('|')})\\s*:`,
);

export function normalizeText(value) {
    return String(value ?? '')
        .replace(/\u00a0/g, ' ')
        .replace(/\r/g, '\n')
        .normalize('NFD')
        .replace(/[\u0300-\u036f]/g, '')
        .toUpperCase();
}

export function normalizeLine(value) {
    return normalizeText(value)
        .replace(/\s+/g, ' ')
        .trim();
}

export function textLines(text) {
    return String(text ?? '')
        .replace(/\u00a0/g, ' ')
        .replace(/\r/g, '\n')
        .replace(/\f/g, '\n')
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
    const text = normalizeText(value).replace(/\s+/g, ' ');
    if (!text) {
        return [];
    }

    const results = [];
    const taken = [];
    const push = (index, length, iso) => {
        if (!iso || taken.some(([start, end]) => index >= start && index < end)) {
            return;
        }
        results.push({ index, iso });
        taken.push([index, index + Math.max(length, iso.length)]);
    };

    const patterns = [
        {
            regex: /\bD\s*(\d{1,2})\s*M\s*(\d{1,2})\s*A\s*(\d{4})\b/g,
            build: (match) => isoDate(match[3], match[2], match[1]),
        },
        {
            regex: /\b(\d{4})[\s/.-]+(\d{1,2})[\s/.-]+(\d{1,2})\b/g,
            build: (match) => isoDate(match[1], match[2], match[3]),
        },
        {
            regex: /\b(\d{1,2})\s+DE\s+([A-Z]{3,9})\s+DE\s+(\d{4})\b/g,
            build: (match) => isoDate(match[3], monthNumber(match[2]), match[1]),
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
            push(match.index || 0, match[0].length, pattern.build(match));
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
        if (digits.length < 9 || digits.length > 15) {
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
    const text = String(value ?? '')
        .replace(/[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}/gi, ' ');
    const candidates = [];
    const regex = /(?:https?:\/\/|www\.)[^\s<>"')]+|(?<!@)\b(?:[a-z0-9-]+\.)+(?:com\.mx|com|mx|net|org|gob\.mx|edu\.mx)(?:\/[^\s<>"')]*)?/gi;
    for (const match of text.matchAll(regex)) {
        const cleaned = match[0].replace(/[.,;]+$/, '');
        if (!cleaned || cleaned.includes('@')) {
            continue;
        }
        const normalized = cleaned.replace(/^https?:\/\//i, '');
        const queryPenalty = normalized.includes('?') ? 100 : 0;
        const deepPathPenalty = normalized.split('/').length > 3 ? 20 : 0;
        candidates.push({
            value: cleaned,
            score: queryPenalty + deepPathPenalty,
            index: match.index ?? 0,
        });
    }
    if (candidates.length === 0) {
        return '';
    }
    candidates.sort((a, b) => (a.score - b.score) || (a.index - b.index));
    return candidates[0].value;
}

export function currencyFrom(value) {
    const text = normalizeText(value);
    if (/\b(USD|DLS|DOLARES|U\.S\.)\b|US\$/.test(text)) {
        return 'USD';
    }
    if (/\bEUR\b|EUROS/.test(text)) {
        return 'EUR';
    }
    if (/\bMXN\b|M\.N\.|PESOS|MONEDA NACIONAL|\bNACIONAL\b/.test(text)) {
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
            const regex = new RegExp(`(^|[^A-Z0-9])${escapeRegex(normalizedAlias)}([^A-Z0-9]|$)`);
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

export function findLabelMatch(raw, label) {
    const normalizedLabel = normalizeLine(label);
    if (!normalizedLabel) {
        return null;
    }
    const upper = normalizeText(raw);
    const escaped = normalizedLabel.split(/\s+/).map(escapeRegex).join('\\s+');
    const startBoundary = /^[A-Z0-9]/.test(normalizedLabel);
    const endBoundary = /[A-Z0-9]$/.test(normalizedLabel);
    const pattern = `${startBoundary ? '(^|[^A-Z0-9])' : ''}${escaped}${endBoundary ? '(?![A-Z0-9])' : ''}`;
    const match = new RegExp(pattern).exec(upper);
    if (!match) {
        return null;
    }
    const prefixLength = startBoundary && match[1] ? match[1].length : 0;
    const start = match.index + prefixLength;
    return {
        start,
        end: match.index + match[0].length,
    };
}

export function hasLabel(raw, label) {
    return findLabelMatch(raw, label) !== null;
}

function isSeparatorChar(char) {
    return /[\s:.;#*\-–—]/.test(char || '');
}

export function valueAfterLabel(raw, label, options = {}) {
    const match = findLabelMatch(raw, label);
    if (!match) {
        return '';
    }
    const labelRaw = raw.slice(match.start, match.end);
    const immediateChar = raw.charAt(match.end);
    const whitespace = raw.slice(match.end).match(/^\s*/)?.[0] || '';
    const nextChar = raw.charAt(match.end + whitespace.length);
    const labelEndsSeparator = /[:.;#*\-–—]/.test(labelRaw.slice(-1));
    const explicitSeparator = /[:.;#*\-–—]/.test(immediateChar) || /[:.;#*\-–—]/.test(nextChar);
    const beforeLabel = raw.slice(0, match.start);
    const startsLine = match.start <= 3 || /\s{2,}$/.test(beforeLabel) || /^\s*$/.test(beforeLabel);
    if (
        !options.allowWhitespace
        && !labelEndsSeparator
        && !explicitSeparator
        && whitespace.length < 2
        && !startsLine
    ) {
        return '';
    }
    let cursor = match.end;
    while (cursor < raw.length && isSeparatorChar(raw.charAt(cursor))) {
        cursor += 1;
    }
    if (cursor >= raw.length) {
        return '';
    }
    const tailRaw = raw.slice(cursor);
    if (!options.allowWhitespace && !labelEndsSeparator && !explicitSeparator && whitespace.length < 2) {
        const firstWord = normalizeLine((tailRaw.match(/^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ]+/) || [''])[0]);
        if (/^(DE|DEL|LA|EL|LOS|LAS|PARA|POR|Y|E|EN|A|AL)$/.test(firstWord)) {
            return '';
        }
    }
    const tailNorm = normalizeText(tailRaw);
    let boundary = tailRaw.length;
    const nextLabel = FIELD_LABEL_PATTERN.exec(tailNorm);
    if (nextLabel) {
        boundary = Math.min(boundary, nextLabel.index);
    }
    const gapIndex = tailRaw.search(/\s{2,}/);
    if (gapIndex >= 0) {
        boundary = Math.min(boundary, gapIndex);
    }
    const value = cleanValue(tailRaw.slice(0, boundary));
    return value && !looksLikeOnlyLabel(value) ? value : '';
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

function canReadNextLineValue(raw, label) {
    const match = findLabelMatch(raw, label);
    if (!match) {
        return false;
    }
    const after = raw.slice(match.end).trim();
    if (match.start <= 3 || /^\s*$/.test(raw.slice(0, match.start))) {
        return after === '' || after.startsWith('(') || after === ':';
    }
    if (after !== '' && !after.startsWith('(')) {
        return false;
    }
    if ((raw.match(/:/g) || []).length > 0) {
        return false;
    }
    const words = raw.match(/[A-Za-zÁÉÍÓÚÜÑáéíóúüñ]+/g) || [];
    if (words.length === 0) {
        return false;
    }
    const capitalized = words.filter((word) => /^[A-ZÁÉÍÓÚÜÑ]/.test(word)).length;
    return capitalized >= 2 && capitalized / words.length >= 0.5;
}

export function findLabeledValue(lines, labels, options = {}) {
    const normalizedLabels = labels.map(normalizeLine).filter(Boolean);
    for (const raw of lines) {
        if (isTableHeader(raw)) {
            continue;
        }
        for (const label of normalizedLabels) {
            if (!hasLabel(raw, label)) {
                continue;
            }
            const sameLine = valueAfterLabel(raw, label);
            if (sameLine && !looksLikeOnlyLabel(sameLine)) {
                const candidate = cleanExtractedValue(sameLine);
                if (candidate && !options.reject?.(candidate)) {
                    return candidate;
                }
            }
        }
    }
    if (options.allowNextLine === false) {
        return '';
    }
    for (let index = 0; index < lines.length; index += 1) {
        const raw = lines[index];
        if (isTableHeader(raw)) {
            continue;
        }
        for (const label of normalizedLabels) {
            if (!hasLabel(raw, label)) {
                continue;
            }
            const sameLine = valueAfterLabel(raw, label);
            if (sameLine && !looksLikeOnlyLabel(sameLine)) {
                continue;
            }
            if (!canReadNextLineValue(raw, label)) {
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
                const cleaned = cleanExtractedValue(candidate);
                if (cleaned) {
                    return cleaned;
                }
            }
        }
    }
    return '';
}

export function findDateNearLabels(lines, labels, options = {}) {
    const normalizedLabels = labels.map(normalizeLine).filter(Boolean);
    for (let index = 0; index < lines.length; index += 1) {
        const raw = lines[index];
        const matched = normalizedLabels.some((label) => hasLabel(raw, label));
        if (!matched) {
            continue;
        }
        const sameLine = parseDateRange(raw);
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
    if (value.length > 100) {
        return false;
    }
    if (/\d{1,2}:\d{2}/.test(value)) {
        return false;
    }
    if (/\b(VIGENCIA|HRS|HORAS|DESDE|HASTA|PAGINA)\b/.test(normalizeLine(value))) {
        return false;
    }
    return !/^\d{1,2}[/.-]\d{1,2}[/.-]\d{2,4}$/.test(value.trim());
}

const AMOUNT_SUFFIX = '(?:\\s*%|\\s*(?:M\\.?\\s*N\\.?|MXN|USD|EUR|EUROS|DLS))?';
const AMOUNT_PATTERN = new RegExp(
    `(?:[$€]\\s*)?\\d{1,3}(?:[.,\\s]\\d{3})+(?:[.,]\\d{1,2})?${AMOUNT_SUFFIX}|(?:[$€]\\s*)?\\d+[.,]\\d{1,2}${AMOUNT_SUFFIX}`,
    'i',
);

export function extractAmountToken(value) {
    const match = String(value ?? '').match(AMOUNT_PATTERN);
    return match ? cleanValue(match[0]) : '';
}

export function findAmountNearLabels(lines, labels, options = {}) {
    const normalizedLabels = labels.map(normalizeLine).filter(Boolean);
    for (let index = 0; index < lines.length; index += 1) {
        const raw = lines[index];
        if (isTableHeader(raw)) {
            continue;
        }
        for (const label of normalizedLabels) {
            const match = findLabelMatch(raw, label);
            if (!match) {
                continue;
            }
            if (raw.charAt(Math.max(0, match.start - 1)) === '(') {
                continue;
            }
            const previousWord = normalizeLine((raw.slice(0, match.start).match(/([A-Za-zÁÉÍÓÚÜÑáéíóúüñ]+)\s*$/) || ['', ''])[1] || '');
            if (/^(DE|DEL|LA|EL|LOS|LAS|AL|A|EN|POR|PARA|SOBRE|CON|SIN|UNA|UN|ESTE|ESTA|ESTOS|ESTAS|SU|SUS)$/.test(previousWord)) {
                continue;
            }
            const sameLine = valueAfterLabel(raw, label, { allowWhitespace: true });
            if (sameLine && looksLikeAmount(sameLine)) {
                const token = extractAmountToken(sameLine);
                if (token) {
                    return token;
                }
            }
            const maxNextLines = options.maxNextLines ?? 2;
            for (let next = index + 1; next <= index + maxNextLines && next < lines.length; next += 1) {
                const candidate = lines[next].trim();
                if (looksLikeAmount(candidate) && !isTableHeader(candidate)) {
                    const token = extractAmountToken(candidate);
                    if (token) {
                        return token;
                    }
                }
            }
        }
    }
    return '';
}

export function findPhoneNearLabels(lines, labels, options = {}) {
    const normalizedLabels = labels.map(normalizeLine).filter(Boolean);
    const columnPhones = [];
    const fullPhones = [];
    const windowSize = options.window ?? 3;
    for (let index = 0; index < lines.length; index += 1) {
        const raw = lines[index];
        let match = null;
        for (const label of normalizedLabels) {
            const found = findLabelMatch(raw, label);
            if (found && (!match || found.start < match.start)) {
                match = found;
            }
        }
        if (!match) {
            continue;
        }
        if (match.end >= raw.replace(/\s+$/, '').length) {
            continue;
        }
        if (!raw.includes(':') && raw.length > 80) {
            continue;
        }
        const beforeLabel = raw.slice(0, match.start);
        const previousGap = [...beforeLabel.matchAll(/\s{2,}(?=\S)/g)].pop();
        const columnStart = previousGap
            ? previousGap.index + previousGap[0].length
            : 0;
        const afterLabel = raw.slice(match.end);
        const gap = /\s{2,}(?=\S)/.exec(afterLabel);
        const nextColumnStart = gap
            ? match.end + gap.index + gap[0].length
            : raw.length;
        for (let offset = 0; offset <= windowSize; offset += 1) {
            const line = lines[index + offset];
            if (!line) {
                continue;
            }
            if (offset === 0) {
                const phones = phonesIn(line);
                columnPhones.push(...phones);
                fullPhones.push(...phones);
            } else {
                columnPhones.push(...phonesIn(line.slice(columnStart, nextColumnStart)));
                fullPhones.push(...phonesIn(line));
            }
        }
    }
    const preferred = (phones) => phones.find((phone) => {
        const digits = digitsOnly(phone);
        return digits.startsWith('800')
            || digits.startsWith('01800')
            || digits.startsWith('001800');
    });
    if (options.prefer800) {
        return preferred(columnPhones) || preferred(fullPhones) || columnPhones[0] || fullPhones[0] || '';
    }
    return columnPhones[0] || fullPhones[0] || '';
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

export { PROVIDERS };
