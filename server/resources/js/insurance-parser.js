import {
    cleanExtractedValue,
    cleanFieldValue,
    confidenceFor,
    currencyFrom,
    datesIn,
    findAmountNearLabels,
    findDateNearLabels,
    findLabelMatch,
    findLabeledValue,
    findPhoneNearLabels,
    hasLabel,
    matchProvider,
    normalizeLine,
    normalizeText,
    parseDateRange,
    parseEmail,
    parsePhone,
    parseWebsite,
    paymentFrequencyFrom,
    textLines,
    valueAfterLabel,
} from './document-fields.js';

const CATEGORY_KEYWORDS = {
    auto: [
        'SEGURO DE AUTOMOVILES', 'SEGURO DE AUTO', 'AUTOMOVIL', 'VEHICULO ASEGURADO',
        'DATOS DEL VEHICULO', 'PLACAS', 'NUMERO DE SERIE', 'VIN', 'RESPONSABILIDAD CIVIL',
    ],
    motorcycle: ['MOTOCICLETA', 'MOTO', 'MOTOS', 'MOTONETA', 'CILINDRAJE', 'MOTOCICLISMO', 'TIPO: MOTOS'],
    home: [
        'SEGURO DE HOGAR', 'SEGURO DE CASA', 'HOGAR', 'INMUEBLE ASEGURADO',
        'UBICACION DEL RIESGO', 'CONTENIDOS', 'TIPO DE INMUEBLE',
    ],
    life: [
        'SEGURO DE VIDA', 'VIDA INDIVIDUAL', 'FALLECIMIENTO', 'BENEFICIARIOS',
        'DESIGNACION DE LOS BENEFICIARIOS', 'SUMA ASEGURADA',
    ],
    travel: ['SEGURO DE VIAJE', 'VIAJE', 'TURISTA', 'DESTINO', 'EQUIPAJE', 'PASAJEROS'],
    pet: ['MASCOTA', 'PERRO', 'GATO', 'MICROCHIP', 'RAZA', 'ESPECIE'],
    business: [
        'SEGURO DE NEGOCIO', 'EMPRESA', 'RAZON SOCIAL', 'GIRO', 'COMERCIO',
        'RESPONSABILIDAD CIVIL EMPRESARIAL',
    ],
    major_medical: [
        'GASTOS MEDICOS MAYORES', 'GMM', 'DEDUCIBLE', 'COASEGURO', 'RED HOSPITALARIA',
        'GAMA HOSPITALARIA', 'BENEFICIO MAXIMO',
    ],
    health: ['SEGURO DE SALUD', 'SALUD', 'HOSPITAL', 'CONSULTA', 'ENFERMEDAD'],
};

const CATEGORY_ORDER = [
    'auto', 'motorcycle', 'home', 'life', 'travel', 'pet', 'business', 'major_medical', 'health',
];

const COVERAGE_NAMES = [
    'DANOS MATERIALES', 'ROBO TOTAL', 'ROBO PARCIAL', 'RESPONSABILIDAD CIVIL',
    'LUC', 'GASTOS MEDICOS', 'HONORARIOS MEDICOS', 'HOSPITALIZACION', 'CIRUGIA',
    'MATERNIDAD', 'PROTECCION DENTAL', 'EMERGENCIAS EN EL EXTRANJERO',
    'ASISTENCIA VIAL', 'ASISTENCIA LEGAL', 'GRUA', 'CRISTALES', 'INCENDIO',
    'INUNDACION', 'TERREMOTO', 'FALLECIMIENTO', 'INVALIDEZ', 'MUERTE ACCIDENTAL',
    'CONSULTA EXTERNA', 'MEDICAMENTOS', 'BENEFICIO MAXIMO',
];

const SUBJECT_LABELS = {
    vehicle: ['DESCRIPCION DEL VEHICULO', 'DESCRIPCION'],
    plate: ['PLACAS', 'PLACA', 'MATRICULA'],
    vin: ['SERIE', 'VIN', 'NUMERO DE SERIE', 'NO. DE SERIE', 'NUMERO DE IDENTIFICACION VEHICULAR'],
    engine: ['MOTOR', 'NUMERO DE MOTOR', 'NO. DE MOTOR'],
    color: ['COLOR'],
    use: ['USO DEL VEHICULO', 'USO'],
    address: ['DIRECCION', 'DOMICILIO', 'UBICACION DEL RIESGO', 'INMUEBLE ASEGURADO'],
    property_type: ['TIPO DE INMUEBLE', 'TIPO DE CONSTRUCCION', 'USO DEL INMUEBLE'],
    contents: ['CONTENIDO ASEGURADO', 'CONTENIDOS'],
    mortgage: ['HIPOTECA', 'ACREEDOR'],
    beneficiaries: ['BENEFICIARIOS', 'DESIGNACION DE LOS BENEFICIARIOS', 'BENEFICIARIO'],
    destination: ['DESTINO DEL VIAJE', 'DESTINO'],
    travel_dates: ['FECHAS DEL VIAJE', 'PERIODO DE VIAJE'],
    passengers: ['PASAJEROS', 'NO. DE PASAJEROS', 'ASEGURADOS'],
    pet: ['NOMBRE DE LA MASCOTA', 'MASCOTA', 'ANIMAL'],
    species: ['ESPECIE'],
    breed: ['RAZA'],
    microchip: ['MICROCHIP', 'CHIP'],
    business: ['NEGOCIO', 'RAZON SOCIAL', 'EMPRESA', 'NOMBRE COMERCIAL'],
    activity: ['GIRO', 'ACTIVIDAD ECONOMICA', 'ACTIVIDAD'],
    plan: ['PLAN DE SEGURO', 'TIPO DE PLAN', 'PLAN CONTRATADO', 'PLAN'],
    network: ['RED HOSPITALARIA', 'TIPO DE RED', 'GAMA HOSPITALARIA', 'HOSPITALES'],
    dependents: ['DEPENDIENTES', 'BENEFICIARIOS'],
    deductible: ['DEDUCIBLE'],
    coinsurance: ['COASEGURO'],
    coinsurance_cap: ['TOPE DE COASEGURO'],
    sum: ['SUMA ASEGURADA', 'BENEFICIO MAXIMO', 'SUMA ASEGURADA TOTAL'],
    request: ['SOLICITUD', 'NUMERO DE SOLICITUD'],
    policy_type: ['TIPO DE DOCUMENTO', 'TIPO DE POLIZA', 'PRODUCTO'],
};

const MOTORCYCLE_MARKER = /\bTIPO\s*:\s*MOTOS?\b|\bMOTONETA\b|\bMOTOCICLETA\b|\bMOTOCICLISMO\b/;
const BUSINESS_MARKER = /\bR\.?C\.?\s+EMPRESAS\b|\bEMPRESAS Y AUTONOMOS\b|\bRESPONSABILIDAD CIVIL GENERAL\b|\bRESPONSABILIDAD CIVIL EMPRESAS\b/;
const LIFE_MARKER = /\bSEGURO\s+(?:DE\s+)?ACCIDENTES PERSONALES\b|\bACCIDENTES PERSONALES COLECTIVO\b|\bSEGURO VIDA GRUPO DEUDORES\b|\bSOLICITUD INDIVIDUAL PARA SEGURO VIDA\b/;

const COVERAGE_STOP = /^(?:DESGLOSE DE COBERTURAS|PRIMA NETA|OTROS DESCUENTOS|FINANCIAMIENTO|GASTOS DE EXPEDICION|I\.?V\.?A\.?|PRIMA TOTAL|TOTAL A PAGAR|TOTAL COBERTURAS|TOTAL POLIZA|IMPORTE POR PAGAR|PAGINA|CARATULA|NOTAS|OBSERVACIONES|IMPORTANTE|ARTICULO|EN TESTIMONIO|CONTACTO|REPORTE DE SINIESTROS?|N\*$|HTTPS?:\/\/|LAS SUMAS ASEGURADAS|A\.N\.A\.|SE INVITA|CANAL DE VENTA|FIRMA DEL|ORIGINAL -|COMPROBANTE|FACTURA|AVISO DE COBRO|COMPANIA MEXICANA DE SEGUROS|TODO SINIESTRO|ESTA POLIZA QUEDA|FOLIO:|GLOSARIO|CONDUCTOR HABITUAL|BENEFICIARIO PREFERENTE|LINEA GNP)/;

function escapeRegex(value) {
    return String(value).replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}

function keywordPresent(normalized, keyword) {
    const cleanKeyword = normalizeLine(keyword);
    if (!cleanKeyword) {
        return false;
    }
    if (/\s/.test(cleanKeyword)) {
        return normalized.includes(cleanKeyword);
    }
    return new RegExp(`(^|[^A-Z0-9])${escapeRegex(cleanKeyword)}(?![A-Z0-9])`).test(normalized);
}

function categoryScores(text) {
    const normalized = normalizeText(text);
    const scores = {};
    for (const [category, keywords] of Object.entries(CATEGORY_KEYWORDS)) {
        scores[category] = keywords.reduce((score, keyword) => {
            return score + (keywordPresent(normalized, keyword) ? (/\s/.test(keyword) ? 3 : 1) : 0);
        }, 0);
    }
    if (MOTORCYCLE_MARKER.test(normalized)) {
        scores.motorcycle = (scores.motorcycle || 0) + 10;
    }
    if (BUSINESS_MARKER.test(normalized)) {
        scores.business = (scores.business || 0) + 8;
    }
    if (LIFE_MARKER.test(normalized)) {
        scores.life = (scores.life || 0) + 10;
    }
    return scores;
}

function detectCategory(text, fallback = 'auto') {
    const scores = categoryScores(text);
    let best = fallback;
    let bestScore = scores[fallback] || 0;
    for (const category of CATEGORY_ORDER) {
        if (category === fallback) {
            continue;
        }
        if ((scores[category] || 0) > bestScore) {
            best = category;
            bestScore = scores[category];
        }
    }
    return best;
}

function looksLikePolicyNumber(value) {
    const clean = cleanFieldValue(value).replace(/\s+/g, '');
    if (clean.length < 5 || clean.length > 32) {
        return false;
    }
    if (!/[0-9]/.test(clean) || !/^[A-Z0-9][A-Z0-9./-]*$/i.test(clean)) {
        return false;
    }
    if (/^\d{1,2}[/.-]\d{1,2}[/.-]\d{2,4}$/.test(clean)) {
        return false;
    }
    return true;
}

function findValidatedValue(lines, labels, validator, options = {}) {
    for (let start = 0; start < lines.length; start += 1) {
        const raw = lines[start];
        if (!labels.some((label) => hasLabel(raw, label))) {
            continue;
        }
        const normalizedRaw = normalizeLine(raw);
        if (/\bCERTIFICADO\s+(?:SAT|DEL EMISOR)\b|\bSERIE DE CERTIFICADO\b/.test(normalizedRaw)) {
            continue;
        }
        for (const label of labels) {
            if (!hasLabel(raw, label)) {
                continue;
            }
            const sameLine = cleanExtractedValue(valueAfterLabel(raw, label));
            if (sameLine && validator(sameLine)) {
                return cleanFieldValue(sameLine);
            }
        }
        const colonCount = (raw.match(/:/g) || []).length;
        if (colonCount > 1) {
            continue;
        }
        const candidate = cleanExtractedValue(findLabeledValue(lines.slice(start, start + 3), labels, options));
        if (candidate && validator(candidate)) {
            return cleanFieldValue(candidate);
        }
    }
    return '';
}

function looksLikeName(value) {
    const text = cleanFieldValue(value);
    if (text.length < 4 || text.length > 90) {
        return false;
    }
    if (/\d/.test(text)) {
        return false;
    }
    if (/[@/:|<>]/.test(text)) {
        return false;
    }
    if (/\.(?:com|mx|net|org|gob)\b/i.test(text)) {
        return false;
    }
    if (/^(?:EL MISMO|LA MISMA|EL MISMO ASEGURADO|MISMO|MISMA|NINGUNO|NINGUNA|NO APLICA|N\/A)$/.test(normalizeLine(text))) {
        return false;
    }
    if (!/^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ.'’` -]+$/.test(text)) {
        return false;
    }
    if (!/[A-Za-zÁÉÍÓÚÜÑáéíóúüñ]/.test(text)) {
        return false;
    }
    const normalized = normalizeLine(text);
    if (/^(NOMBRE|DOMICILIO|DIRECCION|TITULAR|ASEGURADO|CONTRATANTE|RFC|CURP|TEL|TELEFONO)$/.test(normalized)) {
        return false;
    }
    const compact = normalized.replace(/[^A-Z0-9]/g, '');
    if (/^(NOMBRE|NOMBRES|APELLIDO|APELLIDOS|PRIMERAPELLIDO|SEGUNDOAPELLIDO|DOMICILIO|DIRECCION|TITULAR|ASEGURADO|CONTRATANTE|RFC|CURP|TEL|TELEFONO|CORREO|EMAIL|FECHA|FECHANACIMIENTO|VIGENCIA|POLIZA|COTIZACION|PRESUPUESTO|CREDITO|VALOR|CAPITAL|DOCUMENTO|NUMERODOCUMENTO|TIPODEDOCUMENTO|TIPODEPERSONA|TIPO|PESO|ESTATURA|SEXO|EDAD|OCUPACION|ESTADOCIVIL|CIUDAD|ESTADO|POBLACION|GENERO|RESIDENCIA|DIRECCIONRESIDENCIA|AMPAROS|BENEFICIOS|PRIMA|DETALLE|DESCRIPCION|PETICION|VEHICULO|MODELO|MARCA|PLACAS|SERIE|MOTOR|CODIGO|CLIENTE|CIUDADYFECHA|FIRMADELASEGURADO)$/.test(compact)) {
        return false;
    }
    if (/\b(ASEGURADORA|ASEGURADO|CONTRATANTE|POLIZA|SEGUROS?|COMPANIA|TELEFONO|DOMICILIO|DIRECCION|CORREO|AVISO|IMPORTANTE|FUNCIONARIO|ORIGINAL|CLIENTE|AGENTE|CUENTA|CONTRATO|COTIZACION|PRESUPUESTO|CORREDOR|CORREDURIA|DETALLE|DESCRIPCION|PRIMA|PETICION|VEHICULO|CARACTERISTICAS|CREDITO|VALOR|CAPITAL|DOCUMENTO|RESIDENCIA|APELLIDO|APELLIDOS|NOMBRES|PESO|ESTATURA|OCUPACION|AMPAROS|BENEFICIOS|SALDO|DEUDA|CIUDAD|FECHA|HUELLA|FIRMA|TIPO|ESTADO|POBLACION|GENERO|EDAD|SEXO|FIRMADELASEGURADO|FIRMA DEL ASEGURADO)\b/.test(normalized)) {
        return false;
    }
    return true;
}

function looksLikePlate(value) {
    const clean = cleanFieldValue(value).replace(/\s+/g, '').toUpperCase();
    if (!/^[A-Z0-9-]{2,12}$/.test(clean) || !/[A-Z]/.test(clean)) {
        return false;
    }
    if (/^\d+$/.test(clean)) {
        return false;
    }
    if (!/\d/.test(clean) && !/^[A-Z]{2,4}$/.test(clean)) {
        return false;
    }
    return !/^(PRIVADO|PARTICULAR|PUBLICO|CARGA|MOTOS|MOTO|AUTO|CAMION|TRANSPORTE|NINGUNO|NINGUNA|NO|SI|N\/A)$/.test(clean);
}

function looksLikeVin(value) {
    const clean = cleanFieldValue(value).replace(/\s+/g, '');
    return /^[A-HJ-NPR-Z0-9]{11,20}$/i.test(clean);
}

function looksLikeEngine(value) {
    const clean = cleanFieldValue(value).replace(/\s+/g, '');
    return /^[A-Z0-9-]{5,20}$/i.test(clean) && /[0-9]/.test(clean);
}

function looksLikeShortField(value) {
    const normalized = normalizeLine(value);
    return normalized.length >= 3
        && normalized.length <= 40
        && !/[,;:]/.test(value)
        && !/^(CLAVE|TIPO|USO|MARCA|MODELO|CATEGORIA|SERIE|MOTOR|PLACAS|COLOR|DATOS|VEHICULO)$/.test(normalized);
}

function looksLikeVehicleDescription(value) {
    const text = cleanFieldValue(value);
    const normalized = normalizeLine(text);
    if (text.length < 3 || text.length > 130) {
        return false;
    }
    if (!/[A-Za-zÁÉÍÓÚÜÑ]/i.test(text)) {
        return false;
    }
    return !/^(DATOS|VEHICULO|DESCRIPCION|NOMBRE|DOMICILIO|ASEGURADO|POLIZA|SEGURO)$/.test(normalized);
}

function looksLikePercentage(value) {
    return /\d{1,2}(?:[.,]\d+)?\s*%/.test(String(value ?? ''));
}

function findPercentage(lines, labels) {
    for (let index = 0; index < lines.length; index += 1) {
        const raw = lines[index];
        if (!labels.some((label) => hasLabel(raw, label))) {
            continue;
        }
        for (let offset = 0; offset <= 2 && index + offset < lines.length; offset += 1) {
            for (const match of lines[index + offset].matchAll(/(?<!\d)(\d{1,3}(?:[.,]\d+)?)\s*%/g)) {
                const value = Number(match[1].replace(',', '.'));
                if (Number.isFinite(value) && value > 0 && value <= 100) {
                    return `${match[1].replace(',', '.')}%`;
                }
            }
        }
    }
    return '';
}

function addSubject(subjects, key, value) {
    const clean = cleanExtractedValue(value);
    if (!clean || /^(CLAVE|TIPO|USO|MARCA|MODELO|CATEGORIA|SERIE|MOTOR|PLACAS|COLOR|DATOS|VEHICULO|NOMBRE)$/.test(normalizeLine(clean))) {
        return;
    }
    if (subjects.some((entry) => entry.key === key)) {
        return;
    }
    subjects.push({ key, value: clean.slice(0, 240) });
}

function extractSection(lines, labels, maxLines = 6) {
    for (let index = 0; index < lines.length; index += 1) {
        const raw = lines[index];
        const match = labels
            .map((label) => findLabelMatch(raw, label))
            .filter(Boolean)
            .sort((a, b) => a.start - b.start)[0];
        if (!match || match.start > 8) {
            continue;
        }
        const collected = [];
        for (let next = index + 1; next < lines.length && collected.length < maxLines; next += 1) {
            const candidate = lines[next].trim();
            if (!candidate) {
                continue;
            }
            const candidateNormalized = normalizeLine(candidate);
            if (
                candidateNormalized.endsWith(':')
                || /^(COBERTURAS|PRIMA|DEDUCIBLE|BENEFICIARIOS|CONDICIONES|EXCLUSIONES|DATOS|AVISO|TELEFONO)/.test(candidateNormalized)
            ) {
                break;
            }
            if (/^NOMBRE\b.*(PARENTESCO|PARTICIPACION|%)/.test(candidateNormalized)) {
                continue;
            }
            collected.push(candidate);
            if (collected.length >= maxLines) {
                break;
            }
        }
        if (collected.length > 0) {
            return collected.join('\n').slice(0, 1200);
        }
    }
    return '';
}

function stripAccentsKeepCase(value) {
    return String(value ?? '').normalize('NFD').replace(/[\u0300-\u036f]/g, '');
}

function formatCoverageName(value) {
    let name = cleanFieldValue(value).replace(/\s+/g, ' ').trim();
    name = name.replace(/\s+[A-Z]\)\s*$/i, '').replace(/[\s*.:;-]+$/g, '').replace(/^[\s*.:;-]+/g, '');
    if (!name) {
        return '';
    }
    const letters = name.replace(/[^A-Za-zÁÉÍÓÚÜÑáéíóúüñ]/g, '');
    const isUpper = letters.length > 0 && letters === letters.toUpperCase();
    const unaccented = stripAccentsKeepCase(name);
    if (!isUpper) {
        return unaccented;
    }
    const lower = unaccented.toLowerCase();
    return lower.charAt(0).toUpperCase() + lower.slice(1);
}

function formatCoverageStatus(value) {
    const normalized = normalizeLine(value);
    if (/^AMPARAD/.test(normalized)) {
        return 'Amparado';
    }
    if (/^CUBIERT/.test(normalized)) {
        return 'Cubierto';
    }
    if (/^INCLUIDO/.test(normalized)) {
        return 'Incluido';
    }
    if (/^NO APLICA|^N\/A$/.test(normalized)) {
        return 'No aplica';
    }
    return cleanFieldValue(value);
}

function isCoverageHeader(line) {
    const normalized = normalizeLine(line);
    if (!normalized.includes('COBERTURA') && !(normalized.includes('SUMA ASEGURADA') && normalized.includes('DEDUCIBLE'))) {
        return false;
    }
    return normalized.includes('DEDUCIBLE')
        || normalized.includes('PRIMA')
        || normalized.includes('SUMA ASEGURADA')
        || normalized.includes('LIMITE MAXIMO')
        || normalized.includes('ASEGURADA');
}

function isTableHeader(line) {
    const normalized = normalizeLine(line);
    if (/\d/.test(normalized)) {
        return false;
    }
    const headerWords = [
        'COBERTURAS', 'LIMITE MAXIMO', 'DEDUCIBLES', 'PRIMA', 'SUMA ASEGURADA',
        'BENEFICIO MAXIMO', 'DEDUCIBLE', 'COASEGURO',
    ];
    return headerWords.filter((word) => normalized.includes(word)).length >= 2;
}

function moneyTokens(raw) {
    const tokens = [];
    const regex = /\$\s*\d[\d.,]*(?:\s*(?:M\.N\.|MXN|USD|EUR|EUROS))?|\b\d{1,3}(?:[.,\s]\d{3})+(?:[.,]\d{1,2})?\b|\b\d+\.\d{2}\b/g;
    for (const match of raw.matchAll(regex)) {
        const after = raw.slice((match.index || 0) + match[0].length);
        if (/^\s*%/.test(after)) {
            continue;
        }
        const value = cleanFieldValue(match[0]);
        if (value) {
            tokens.push({ index: match.index || 0, value });
        }
    }
    return tokens;
}

function parseCoverageRow(raw, pendingName = '') {
    let source = String(raw ?? '').trim();
    source = source.replace(/^\d{1,3}[._-]?\s+(?=[A-ZÁÉÍÓÚÑ])/i, '');
    if (pendingName) {
        source = `${pendingName} ${source}`;
    }
    if (!source) {
        return null;
    }
    const money = moneyTokens(source);
    const statusMatch = /(AMPARAD[OA]|CUBIERTO|CUBIERTA|INCLUIDO|NO APLICA|N\/A)\b/i.exec(source);
    const firstMoney = money[0] || null;
    const moneyIndex = firstMoney ? firstMoney.index : Infinity;
    const statusIndex = statusMatch ? statusMatch.index : Infinity;
    const firstMarker = Math.min(moneyIndex, statusIndex);
    if (!Number.isFinite(firstMarker) || firstMarker <= 0) {
        return null;
    }

    let name = source.slice(0, firstMarker).replace(/\s+/g, ' ').trim();
    name = name.replace(/\s+[A-Z]\)\s*$/i, '').replace(/[\s*.:;-]+$/g, '').replace(/^[\s*.:;-]+/g, '');
    name = name.replace(/\s+(?:CUBRE|PROVEE|ENDOSO ESPECIAL)\b.*$/i, '').trim();
    name = name.replace(/\s+VALOR COMERCIAL\b.*$/i, '').trim();
    if (!name || name.length < 3 || name.length > 150) {
        return null;
    }
    const nameNormalized = normalizeLine(name);
    if (
        /^(OPERA SUB|LAS SUMAS|NOTA|IMPORTANTE|ARTICULO|PRIMA|TOTAL|PAGINA|COBERTURAS)/.test(nameNormalized)
        || !/[A-ZÁÉÍÓÚÜÑ]/i.test(name)
    ) {
        return null;
    }

    const formattedName = formatCoverageName(name);
    if (!formattedName) {
        return null;
    }

    let amount = '';
    let notes = '';
    if (moneyIndex < statusIndex) {
        amount = firstMoney.value.slice(0, 80);
    } else if (statusMatch) {
        notes = formatCoverageStatus(statusMatch[1]);
    }
    const commercialMatch = source.slice(0, firstMarker).match(/\bVALOR COMERCIAL(?:\s+AL\s+\d+\s*%)?/i);
    if (commercialMatch) {
        amount = cleanFieldValue(commercialMatch[0]).slice(0, 80);
        notes = moneyIndex < statusIndex ? `Deducible ${firstMoney.value}`.slice(0, 80) : notes;
    }

    return {
        key: normalizeLine(formattedName),
        name: formattedName,
        amount,
        notes,
    };
}

function extractCoverages(lines) {
    let headerIndex = -1;
    for (let index = 0; index < Math.min(lines.length, 220); index += 1) {
        if (isCoverageHeader(lines[index])) {
            headerIndex = index;
            break;
        }
    }

    const found = [];
    const seen = new Set();
    if (headerIndex >= 0) {
        let pending = '';
        const limit = Math.min(lines.length, headerIndex + 60);
        for (let index = headerIndex + 1; index < limit && found.length < 16; index += 1) {
            const raw = lines[index];
            const normalized = normalizeLine(raw);
            if (COVERAGE_STOP.test(normalized)) {
                break;
            }
            if (!raw.trim() || isTableHeader(raw) || normalized.startsWith('DESGLOSE DE COBERTURAS')) {
                continue;
            }
            if (/^OPERA SUB|^LAS SUMAS ASEGURADAS/.test(normalized)) {
                pending = '';
                continue;
            }
            const hasMarker = moneyTokens(raw).length > 0
                || /(AMPARAD[OA]|CUBIERTO|CUBIERTA|INCLUIDO|NO APLICA|N\/A)\b/i.test(raw);
            if (!hasMarker) {
                const stripped = raw.trim().replace(/^\d{1,3}[._-]?\s+(?=[A-ZÁÉÍÓÚÑ])/i, '');
                if (/^\d{1,3}[._-]?\s+[A-ZÁÉÍÓÚÑ]/i.test(raw.trim()) && raw.trim().length < 150) {
                    pending = stripped;
                } else {
                    pending = '';
                }
                continue;
            }
            const parsed = parseCoverageRow(raw, pending);
            pending = '';
            if (!parsed || seen.has(parsed.key)) {
                continue;
            }
            seen.add(parsed.key);
            found.push(parsed);
        }
    }

    if (found.length > 0) {
        return found.map(({ key, ...coverage }) => coverage);
    }

    for (const line of lines.slice(0, 160)) {
        const normalized = normalizeLine(line);
        if (normalized.length > 130 || normalized.includes('GASTOS MEDICOS MAYORES')) {
            continue;
        }
        if (/^(CARATULA|POLIZA|SEGURO DE|DATOS DE|GASTOS MEDICOS MAYORES)/.test(normalized) && !/\d/.test(normalized)) {
            continue;
        }
        const matchedNames = COVERAGE_NAMES.filter((name) => keywordPresent(normalized, name));
        const matchedName = matchedNames.length > 0 ? matchedNames[0] : '';
        if (!matchedName) {
            continue;
        }
        const key = normalizeLine(matchedName);
        if (seen.has(key) || found.length >= 16) {
            continue;
        }
        const amountMatch = line.match(/\$?\s?\d[\d.,]*(?:\s*(?:M\.N\.|MXN|USD|EUR|%|)|)/i);
        const amount = amountMatch ? cleanFieldValue(amountMatch[0]).slice(0, 80) : '';
        const notes = !amount && /CUBIERTO/i.test(line)
            ? 'Cubierto'
            : (!amount && /AMPARAD[OA]/i.test(line)
                ? 'Amparado'
                : (!amount && /INCLUIDO/i.test(line)
                    ? 'Incluido'
                    : (!amount && /NO APLICA|N\/A/i.test(line) ? 'No aplica' : '')));
        if (!amount && !notes) {
            continue;
        }
        seen.add(key);
        found.push({
            name: formatCoverageName(matchedName),
            amount,
            notes,
        });
    }
    return found;
}

function findCoverageDeductible(lines) {
    const headerIndex = lines.findIndex((line) => isCoverageHeader(line));
    if (headerIndex < 0) {
        return '';
    }
    const limit = Math.min(lines.length, headerIndex + 16);
    for (let index = headerIndex + 1; index < limit; index += 1) {
        const raw = lines[index];
        if (COVERAGE_STOP.test(normalizeLine(raw))) {
            break;
        }
        for (const match of raw.matchAll(/(?<!\d)(\d{1,3}(?:[.,]\d+)?)\s*%/g)) {
            const value = Number(match[1].replace(',', '.'));
            if (Number.isFinite(value) && value > 0 && value <= 100) {
                return `${match[1].replace(',', '.')}%`;
            }
        }
    }
    return '';
}

function findTableColumnValue(lines, labels, validator) {
    for (let index = 0; index < lines.length; index += 1) {
        const raw = lines[index];
        const cells = raw.split(/\s{2,}/).map((cell) => cell.trim()).filter(Boolean);
        if (cells.length < 2) {
            continue;
        }
        const cellIndex = cells.findIndex((cell) => labels.some((label) => hasLabel(cell, label)));
        if (cellIndex < 0) {
            continue;
        }
        for (let next = index + 1; next <= index + 3 && next < lines.length; next += 1) {
            const row = lines[next].trim();
            if (!row || isTableHeader(row)) {
                continue;
            }
            const rowCells = row.split(/\s{2,}/).map((cell) => cell.trim()).filter(Boolean);
            if (rowCells.length > cellIndex) {
                const candidate = cleanFieldValue(rowCells[cellIndex]);
                if (candidate && validator(candidate)) {
                    return candidate;
                }
            }
        }
    }
    return '';
}

function inferProduct(lines) {
    const planNames = /^(?:AMPLIA|AMPLIA PLUS|BASICA|RESTRINGIDA|LIMITADA|TODO RIESGO|INTEGRAL|SUPERIOR|PREFERENTE)$/;
    for (const raw of lines.slice(0, 100)) {
        if (planNames.test(normalizeLine(raw))) {
            return cleanFieldValue(raw);
        }
    }
    for (const raw of lines.slice(0, 25)) {
        const match = raw.match(/\b(?:DEL\s+)?SEGURO\s+(?:DE\s+)?(.{5,80})$/i);
        if (!match) {
            continue;
        }
        const candidate = cleanFieldValue(match[1]).replace(/[\s.;:-]+$/g, '');
        const words = candidate.split(/\s+/).filter(Boolean);
        if (candidate.length >= 5 && words.length >= 2) {
            return candidate.slice(0, 120);
        }
    }
    return '';
}

function composeVehicleDescription(description, brandValue, modelValue) {
    let composed = cleanFieldValue(description).replace(/\s*\.\s*$/g, '').replace(/\s+/g, ' ').trim();
    if (!composed) {
        return '';
    }
    const brand = cleanFieldValue(brandValue);
    const normalizedBrand = normalizeLine(brand);
    const brandStop = /^(MOTOS?|MOTONETAS?|MOTOCICLETAS?|PARTICULAR|PRIVADO|PUBLICO|CARGA|AUTO|AUTOMOVIL|CAMION|PICKUP)$/;
    if (
        brand
        && brand.length <= 30
        && looksLikeShortField(brand)
        && !brandStop.test(normalizedBrand)
        && !normalizeLine(composed).includes(normalizedBrand)
    ) {
        composed = `${brand} ${composed}`;
    }
    const model = cleanFieldValue(modelValue);
    if (/^\d{4}$/.test(model) && !new RegExp(`\\b${model}\\b`).test(composed)) {
        composed = `${composed} ${model}`;
    }
    return composed.length <= 130 ? composed : composed.slice(0, 130).trim();
}

function findVehicleDescription(lines) {
    const sectionIndex = lines.findIndex((line) => {
        const normalized = normalizeLine(line);
        return /\b(?:VEHICULO ASEGURADO|DATOS DEL VEHICULO)\b/.test(normalized)
            && !/\bDESCRIPCION\b/.test(normalized);
    });
    const scopes = sectionIndex >= 0
        ? [lines.slice(sectionIndex, Math.min(lines.length, sectionIndex + 45)), lines]
        : [lines];
    for (const scope of scopes) {
        const description = findValidatedValue(
            scope,
            SUBJECT_LABELS.vehicle,
            looksLikeVehicleDescription,
        );
        if (!description) {
            continue;
        }
        const brand = cleanExtractedValue(findLabeledValue(scope, ['MARCA']));
        const model = cleanExtractedValue(findLabeledValue(scope, ['MODELO']));
        return composeVehicleDescription(description, brand, model);
    }
    for (const raw of lines.slice(0, 160)) {
        const match = raw.match(/\b((?:19|20)\d{2})\s+([A-Za-zÁÉÍÓÚÜÑ][A-Za-z0-9ÁÉÍÓÚÜÑáéíóúüñ .-]{2,40}?)\s+(?=[A-HJ-NPR-Z0-9]{17}\b)/i);
        if (match) {
            const vehicle = `${cleanFieldValue(match[2])} ${match[1]}`.replace(/\s+/g, ' ').trim();
            if (looksLikeVehicleDescription(vehicle)) {
                return vehicle;
            }
        }
    }
    const brand = cleanExtractedValue(findLabeledValue(lines, ['MARCA']));
    const model = cleanExtractedValue(findLabeledValue(lines, ['MODELO']));
    const parts = [brand, model]
        .map((value) => cleanExtractedValue(value))
        .filter((value) => value && looksLikeShortField(value));
    const joined = parts.join(' ').replace(/\s+/g, ' ').trim();
    return joined.length <= 130 ? joined : '';
}

function findLooseVin(lines) {
    for (const raw of lines.slice(0, 160)) {
        const normalized = normalizeLine(raw);
        if (/\b(?:POLIZA|FACTURA|CFDI|UUID|FOLIO|CERTIFICADO|TELEFONO|CORREO)\b/.test(normalized)) {
            continue;
        }
        const match = raw.match(/\b([A-HJ-NPR-Z0-9]{17})\b/i);
        if (match && /\d/.test(match[1]) && /[A-Z]/i.test(match[1])) {
            return match[1].toUpperCase();
        }
    }
    return '';
}

function buildSubjectList(category, lines, fields) {
    const sourceLines = lines.slice(0, 180);
    const subjects = [];
    if (['auto', 'motorcycle'].includes(category)) {
        addSubject(subjects, 'vehicle', findVehicleDescription(sourceLines));
        addSubject(subjects, 'plate', findValidatedValue(sourceLines, SUBJECT_LABELS.plate, looksLikePlate));
        addSubject(
            subjects,
            'vin',
            findValidatedValue(sourceLines, SUBJECT_LABELS.vin, looksLikeVin) || findLooseVin(sourceLines),
        );
        addSubject(subjects, 'engine', findValidatedValue(sourceLines, SUBJECT_LABELS.engine, looksLikeEngine));
        addSubject(subjects, 'color', findValidatedValue(sourceLines, SUBJECT_LABELS.color, looksLikeShortField));
        addSubject(subjects, 'use', findValidatedValue(sourceLines, SUBJECT_LABELS.use, looksLikeShortField));
    } else if (category === 'home') {
        addSubject(subjects, 'address', findLabeledValue(sourceLines, SUBJECT_LABELS.address));
        addSubject(subjects, 'property_type', findLabeledValue(sourceLines, SUBJECT_LABELS.property_type));
        addSubject(subjects, 'contents', findLabeledValue(sourceLines, SUBJECT_LABELS.contents));
        addSubject(subjects, 'mortgage', findLabeledValue(sourceLines, SUBJECT_LABELS.mortgage));
    } else if (category === 'life') {
        addSubject(subjects, 'beneficiaries', extractSection(sourceLines, SUBJECT_LABELS.beneficiaries, 4));
        addSubject(subjects, 'sum', fields.insuredSum);
    } else if (category === 'travel') {
        addSubject(subjects, 'destination', findLabeledValue(sourceLines, SUBJECT_LABELS.destination));
        addSubject(subjects, 'travel_dates', findLabeledValue(sourceLines, SUBJECT_LABELS.travel_dates));
        addSubject(subjects, 'passengers', findLabeledValue(sourceLines, SUBJECT_LABELS.passengers));
    } else if (category === 'pet') {
        addSubject(subjects, 'pet', findLabeledValue(sourceLines, SUBJECT_LABELS.pet));
        addSubject(subjects, 'species', findLabeledValue(sourceLines, SUBJECT_LABELS.species));
        addSubject(subjects, 'breed', findLabeledValue(sourceLines, SUBJECT_LABELS.breed));
        addSubject(subjects, 'microchip', findLabeledValue(sourceLines, SUBJECT_LABELS.microchip));
    } else if (category === 'business') {
        addSubject(subjects, 'business', findLabeledValue(sourceLines, SUBJECT_LABELS.business));
        addSubject(
            subjects,
            'address',
            findLabeledValue(sourceLines, ['SITUACION DEL RIESGO'])
                || findLabeledValue(sourceLines, SUBJECT_LABELS.address),
        );
        const activity = findLabeledValue(sourceLines, SUBJECT_LABELS.activity);
        addSubject(subjects, 'activity', activity.replace(/^\d{4,}\s*/, ''));
    } else if (['health', 'major_medical'].includes(category)) {
        addSubject(subjects, 'plan', fields.product);
        addSubject(subjects, 'network', findLabeledValue(sourceLines, SUBJECT_LABELS.network));
        addSubject(subjects, 'dependents', findLabeledValue(sourceLines, SUBJECT_LABELS.dependents));
        const deductible = findAmountNearLabels(sourceLines, SUBJECT_LABELS.deductible);
        const coinsurance = findPercentage(sourceLines, SUBJECT_LABELS.coinsurance);
        const coinsuranceCap = findAmountNearLabels(sourceLines, SUBJECT_LABELS.coinsurance_cap);
        addSubject(subjects, 'deductible', deductible);
        addSubject(subjects, 'coinsurance', coinsurance);
        addSubject(subjects, 'coinsurance_cap', coinsuranceCap);
    } else {
        addSubject(subjects, 'sum', fields.insuredSum);
    }
    return subjects;
}

function findPolicyNumber(lines) {
    const policyBlocked = /(?:TIPO DE POLIZA|DERECHOS DE POLIZA|FOLIO DE POLIZA|PRIMA DE POLIZA|PERIODO DE POLIZA|VIGENCIA DE POLIZA)/;
    const usableLines = lines.filter((line) => !policyBlocked.test(normalizeLine(line)));
    const direct = findValidatedValue(
        usableLines,
        ['NO. DE POLIZA', 'NO. POLIZA', 'NUMERO DE POLIZA', 'POLIZA NUMERO', 'POLIZA NO', 'POLIZA:', 'POLIZA'],
        looksLikePolicyNumber,
    );
    if (direct) {
        return cleanFieldValue(direct).replace(/\s+/g, '');
    }
    for (const line of usableLines) {
        const match = normalizeLine(line).match(/\bPOLIZA\s*[:#-]?\s*([A-Z0-9][A-Z0-9./-]{4,30})\b/);
        if (match && looksLikePolicyNumber(match[1])) {
            return cleanFieldValue(match[1]);
        }
    }
    return '';
}

function findMemberNumber(lines, policyNumber) {
    const labels = [
        'NUMERO DE CERTIFICADO', 'NO. CERTIFICADO', 'CERTIFICADO:',
        'NUMERO DE AFILIADO', 'NO. AFILIADO', 'AFILIADO:',
        'NUMERO DE CONTRATO', 'NO. CONTRATO', 'CONTRATO:',
        'MEMBER ID', 'MIEMBRO',
    ];
    return findValidatedValue(lines, labels, (candidate) => {
        return looksLikePolicyNumber(candidate) && candidate !== policyNumber;
    });
}

function cleanAgentName(value) {
    return cleanFieldValue(value)
        .replace(/\b(?:TEL\.?|TELÉFONO|TELEFONO|CEL\.?|CELULAR)\s*[:.]?\s*[\d\s().-]{7,}.*$/i, '')
        .replace(/^[\d\s./–—-]+(?=[A-Za-zÁÉÍÓÚÜÑáéíóúüñ])/, '')
        .replace(/\s+(?:CORREDURIA|CORREDURÍA|AGENCIA)\b.*$/i, '')
        .replace(/\s{2,}/g, ' ')
        .trim();
}

function findAgentName(lines) {
    const labels = [
        'NOMBRE DEL AGENTE', 'NOMBRE AGENTE', 'AGENTE', 'ASESOR', 'PROMOTOR',
        'CONDUCTO', 'NOMBRE DEL MEDIADOR', 'MEDIADOR',
    ];
    for (let index = 0; index < lines.length; index += 1) {
        const raw = lines[index];
        if (/^TIPO MEDIADOR\b/.test(normalizeLine(raw))) {
            continue;
        }
        for (const label of labels) {
            if (!hasLabel(raw, label)) {
                continue;
            }
            const extracted = valueAfterLabel(raw, label);
            const cleaned = cleanAgentName(extracted);
            if (cleaned && looksLikeName(cleaned)) {
                return cleaned;
            }
            if (!extracted) {
                const normalizedRaw = normalizeLine(raw).replace(/[:.\s]+$/g, '');
                const normalizedLabel = normalizeLine(label);
                if (normalizedRaw === normalizedLabel || normalizedRaw.endsWith(` ${normalizedLabel}`)) {
                    for (let next = index + 1; next <= index + 2 && next < lines.length; next += 1) {
                        const candidate = cleanAgentName(cleanExtractedValue(lines[next]));
                        if (candidate && looksLikeName(candidate)) {
                            return candidate;
                        }
                    }
                }
            }
        }
    }
    return '';
}

function findAmountByPriority(lines, labels) {
    for (const label of labels) {
        const value = findAmountNearLabels(lines, [label]);
        if (value) {
            return value;
        }
    }
    return '';
}

function findEmergencyPhone(lines) {
    const priority = findPhoneNearLabels(
        lines,
        [
            'REPORTE DE SINIESTROS', 'REPORTE DE SINIESTRO', 'SINIESTROS', 'SINIESTRO',
            'EMERGENCIA', 'CENTRAL DE EMERGENCIA', 'LINEA DE ATENCION', '24 HORAS', '24 HRS',
        ],
        { prefer800: true, window: 6 },
    );
    if (priority) {
        return priority;
    }
    const labeled = findPhoneNearLabels(
        lines,
        ['ASISTENCIA', 'LLAMAR AL'],
        { prefer800: true },
    );
    if (labeled) {
        return labeled;
    }
    const phones = [];
    for (const line of lines) {
        phones.push(...(line.match(/(?:\+?\d[\d\s().-]{8,}\d)/g) || []));
    }
    const cleaned = phones
        .map((phone) => parsePhone(phone))
        .filter((phone) => phone && phone.replace(/\D/g, '').startsWith('800'));
    return cleaned[0] || '';
}

function lastDateNearLines(lines, labels) {
    const normalizedLabels = labels.map(normalizeLine).filter(Boolean);
    for (let index = 0; index < lines.length; index += 1) {
        const raw = lines[index];
        if (!normalizedLabels.some((label) => hasLabel(raw, label))) {
            continue;
        }
        const dates = datesIn(raw);
        if (dates.length > 0) {
            return dates[dates.length - 1];
        }
        for (let next = index + 1; next <= index + 2 && next < lines.length; next += 1) {
            const found = datesIn(lines[next]);
            if (found.length > 0) {
                return found[found.length - 1];
            }
        }
    }
    return '';
}

function firstDateNearLines(lines, labels) {
    const normalizedLabels = labels.map(normalizeLine).filter(Boolean);
    for (let index = 0; index < lines.length; index += 1) {
        const raw = lines[index];
        if (!normalizedLabels.some((label) => hasLabel(raw, label))) {
            continue;
        }
        const dates = datesIn(raw);
        if (dates.length > 0) {
            return dates[0];
        }
        for (let next = index + 1; next <= index + 2 && next < lines.length; next += 1) {
            const found = datesIn(lines[next]);
            if (found.length > 0) {
                return found[0];
            }
        }
    }
    return '';
}

function findValiditySequence(lines) {
    for (let index = 0; index < lines.length; index += 1) {
        const normalized = normalizeLine(lines[index]);
        if (!/\bDESDE\b/.test(normalized) || !/\bHASTA\b/.test(normalized)) {
            continue;
        }
        let dates = datesIn(lines[index]);
        if (dates.length < 2) {
            for (let next = index + 1; next <= index + 6 && next < lines.length; next += 1) {
                const found = datesIn(lines[next]);
                if (found.length >= 2) {
                    dates = found;
                    break;
                }
            }
        }
        if (dates.length >= 3) {
            return { from: dates[dates.length - 2], until: dates[dates.length - 1] };
        }
        if (dates.length === 2) {
            return { from: dates[0], until: dates[1] };
        }
    }
    return null;
}

function findValidityRange(lines) {
    const sequence = findValiditySequence(lines);
    if (sequence?.from && sequence?.until) {
        return sequence;
    }
    for (const line of lines) {
        const normalized = normalizeLine(line);
        if (!/\bVIGENCIA\b|\bPOLICY PERIOD\b/.test(normalized)) {
            continue;
        }
        const dates = datesIn(line);
        if (dates.length >= 2) {
            return { from: dates[0], until: dates[1] };
        }
    }
    let validFrom = firstDateNearLines(lines, [
        'VIGENCIA DESDE', 'DESDE LAS 12', 'FECHA DE INICIO DE VIGENCIA',
        'INICIO DE VIGENCIA', 'VIGENCIA DE', 'INICIO DE COBERTURA',
        'FECHA DE INICIO', 'DESDE',
    ]);
    let validUntil = lastDateNearLines(lines, [
        'VIGENCIA HASTA', 'HASTA LAS 12', 'FECHA DE FIN DE VIGENCIA',
        'FIN DE VIGENCIA', 'FECHA DE VENCIMIENTO', 'VENCIMIENTO',
        'TERMINO DE COBERTURA', 'FIN DE COBERTURA', 'FECHA DE FIN', 'HASTA',
    ]);
    if (!validFrom || !validUntil) {
        const generalRange = findDateNearLabels(lines, ['VIGENCIA']);
        validFrom = validFrom || generalRange.start;
        validUntil = validUntil || generalRange.end;
    }
    return { from: validFrom, until: validUntil };
}

export function parseInsuranceText(text, options = {}) {
    const lines = textLines(text);
    const categoryHint = options.categoryHint || 'auto';
    const category = detectCategory(text, categoryHint);

    const providerLabel = cleanExtractedValue(findLabeledValue(lines, ['ASEGURADORA', 'COMPANIA ASEGURADORA', 'INSTITUCION DE SEGUROS']));
    const provider = matchProvider(text) || matchProvider(providerLabel) || cleanFieldValue(providerLabel);

    const rawProduct = cleanExtractedValue(findLabeledValue(
        lines,
        ['PLAN DE SEGURO', 'TIPO DE PLAN', 'PLAN CONTRATADO', 'PRODUCTO', 'PAQUETE', 'COBERTURA', 'PLAN'],
    )).replace(/\s+(?:PAGOS SUBSECUENTES|RECARGOS|PRIMA NETA|PRIMA TOTAL|GASTOS|I\.?V\.?A\.?).*$/i, '');
    const product = (rawProduct && rawProduct.length <= 120 ? rawProduct : rawProduct.slice(0, 120))
        || inferProduct(lines);

    const policyNumber = findPolicyNumber(lines);
    const memberId = findMemberNumber(lines, policyNumber);

    const holder = findValidatedValue(
        lines,
        ['NOMBRE DEL ASEGURADO', 'ASEGURADO TITULAR', 'ASEGURADO', 'TITULAR', 'PACIENTE'],
        looksLikeName,
    ) || findTableColumnValue(
        lines,
        ['NOMBRE'],
        looksLikeName,
    ) || findValidatedValue(
        lines,
        ['NOMBRE DEL CONTRATANTE', 'CONTRATANTE', 'PROPIETARIO/CONTRATANTE', 'TOMADOR'],
        looksLikeName,
    );

    const validity = findValidityRange(lines);
    const validFrom = validity.from;
    const validUntil = validity.until;

    const nextPaymentDate = findDateNearLabels(lines, [
        'FECHA LIMITE DE PAGO', 'PAGUE ANTES DE', 'PROXIMO PAGO', 'SIGUIENTE PAGO',
        'FECHA DE PAGO', 'PROXIMO VENCIMIENTO', 'FECHA DE RENOVACION',
    ]).start;

    const normalizedText = normalizeText(text);
    let status = 'active';
    if (/\bCANCELADA\b/.test(normalizedText)) {
        status = 'cancelled';
    } else if (/\bVENCIDA\b|\bPOLIZA VENCIDA\b/.test(normalizedText)) {
        status = 'expired';
    } else if (/\bPOR RENOVAR\b|\bRENOVACION PENDIENTE\b/.test(normalizedText)) {
        status = 'pending';
    }

    const emergencyPhone = findEmergencyPhone(lines);
    const assistancePhone = findPhoneNearLabels(
        lines,
        ['ASISTENCIA VIAL', 'ASISTENCIA 24', 'ASISTENCIA', 'GRUA', 'AUXILIO VIAL'],
        { prefer800: true },
    );
    const agentPhone = findPhoneNearLabels(
        lines,
        [
            'TELEFONO DEL AGENTE', 'TEL DEL AGENTE', 'AGENTE', 'ASESOR', 'PROMOTOR',
            'AJUSTADOR', 'TELF. MEDIADOR', 'TELF MEDIADOR', 'TEL. MEDIADOR', 'TELEFONO MEDIADOR', 'MEDIADOR',
        ],
    );
    const agentName = findAgentName(lines);

    const email = parseEmail(text);
    const website = parseWebsite(text);

    const coverages = extractCoverages(lines);
    const coverageInsuredSum = coverages.find((coverage) => coverage.amount)?.amount || '';

    const premium = findAmountByPriority(lines, [
        'PRIMA TOTAL ANUAL', 'PRIMA TOTAL', 'TOTAL A PAGAR', 'IMPORTE POR PAGAR', 'TOTAL POLIZA',
        'PRIMA ANUAL', 'PRIMA NETA ANUAL', 'PRIMA NETA', 'PRIMA',
    ]);
    const insuredSum = findAmountNearLabels(lines, [
        'SUMA ASEGURADA', 'BENEFICIO MAXIMO', 'LIMITE MAXIMO DE RESPONSABILIDAD',
        'SUMA ASEGURADA TOTAL',
    ]) || coverageInsuredSum;
    const deductibleAmount = findAmountNearLabels(lines, SUBJECT_LABELS.deductible);
    const deductiblePercent = deductibleAmount ? '' : findCoverageDeductible(lines);
    const coinsurance = findPercentage(lines, SUBJECT_LABELS.coinsurance);
    const coinsuranceCap = findAmountNearLabels(lines, SUBJECT_LABELS.coinsurance_cap);
    const deductible = [
        deductibleAmount || deductiblePercent,
        coinsurance ? `Coaseguro ${coinsurance}` : '',
        coinsuranceCap ? `Tope ${coinsuranceCap}` : '',
    ].filter(Boolean).join(' · ').slice(0, 120);

    const frequencyValue = findLabeledValue(lines, ['FRECUENCIA DE PAGO', 'FORMA DE PAGO', 'PERIODICIDAD']);
    const paymentFrequency = paymentFrequencyFrom(frequencyValue) || paymentFrequencyFrom(text);
    const currencyLabel = cleanExtractedValue(findLabeledValue(lines, ['MONEDA']));
    const currency = currencyFrom(currencyLabel)
        || currencyFrom(premium)
        || currencyFrom(insuredSum)
        || currencyFrom(text)
        || 'MXN';

    const fields = {
        provider,
        product,
        policyNumber,
        memberId,
        holder,
        validFrom,
        validUntil,
        status,
        emergencyPhone,
        assistancePhone,
        agentName,
        agentPhone,
        email,
        website,
        premium,
        currency,
        paymentFrequency,
        nextPaymentDate,
        insuredSum,
        deductible,
    };

    const subject = buildSubjectList(category, lines, fields);
    const notes = extractSection(
        lines,
        ['EN CASO DE SINIESTRO', 'COMO REPORTAR', 'QUE HACER EN CASO', 'INSTRUCCIONES EN CASO'],
        6,
    );

    const detectedFields = Object.values(fields).filter((value) => String(value ?? '').trim()).length
        + subject.length
        + coverages.length;

    const title = provider && product ? `${provider} · ${product}` : (provider || product);

    return {
        category,
        title,
        ...fields,
        subject,
        coverages,
        notes,
        confidence: confidenceFor([
            provider, product, policyNumber, memberId, holder, validFrom, validUntil,
            emergencyPhone, assistancePhone, agentName, agentPhone, email, website,
            premium, paymentFrequency, nextPaymentDate, insuredSum, deductible,
        ]),
        detectedFields,
        dates: datesIn(text).slice(0, 4),
    };
}

export { CATEGORY_KEYWORDS, detectCategory };
