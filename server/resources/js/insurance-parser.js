import {
    cleanExtractedValue,
    cleanFieldValue,
    confidenceFor,
    currencyFrom,
    datesIn,
    findAmountNearLabels,
    findDateNearLabels,
    findLabeledValue,
    findPhoneNearLabels,
    matchProvider,
    normalizeLine,
    normalizeText,
    parseDateRange,
    parseEmail,
    parsePhone,
    parseWebsite,
    paymentFrequencyFrom,
    textLines,
} from './document-fields.js';

const CATEGORY_KEYWORDS = {
    auto: [
        'SEGURO DE AUTOMOVILES', 'SEGURO DE AUTO', 'AUTOMOVIL', 'VEHICULO ASEGURADO',
        'DATOS DEL VEHICULO', 'PLACAS', 'NUMERO DE SERIE', 'VIN', 'RESPONSABILIDAD CIVIL',
    ],
    motorcycle: ['MOTOCICLETA', 'MOTO', 'CILINDRAJE', 'MOTOCICLISMO'],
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

function categoryScores(text) {
    const normalized = normalizeText(text);
    const scores = {};
    for (const [category, keywords] of Object.entries(CATEGORY_KEYWORDS)) {
        scores[category] = keywords.reduce((score, keyword) => {
            return score + (normalized.includes(keyword) ? (keyword.includes(' ') ? 3 : 1) : 0);
        }, 0);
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
    const normalizedLabels = labels.map(normalizeLine).filter(Boolean);
    for (let start = 0; start < lines.length; start += 1) {
        const normalized = normalizeLine(lines[start]);
        if (!normalizedLabels.some((label) => normalized.includes(label))) {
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
    if (/^(NOMBRE|DOMICILIO|DIRECCION|TITULAR|ASEGURADO|CONTRATANTE|RFC|CURP|TEL|TELEFONO)$/.test(normalizeLine(text))) {
        return false;
    }
    return /[A-ZÁÉÍÓÚÜÑ]/i.test(text);
}

function looksLikePlate(value) {
    const clean = cleanFieldValue(value).replace(/\s+/g, '');
    return /^[A-Z0-9-]{5,12}$/i.test(clean) && /[0-9]/.test(clean) && /[A-Z]/i.test(clean);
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
        && !/[,;]/.test(value)
        && !/^(CLAVE|TIPO|USO|MARCA|MODELO|CATEGORIA|SERIE|MOTOR|PLACAS|COLOR|DATOS|VEHICULO)$/.test(normalized);
}

function looksLikePercentage(value) {
    return /\d{1,2}(?:[.,]\d+)?\s*%/.test(String(value ?? ''));
}

function findPercentage(lines, labels) {
    const normalizedLabels = labels.map(normalizeLine).filter(Boolean);
    for (let index = 0; index < lines.length; index += 1) {
        const normalized = normalizeLine(lines[index]);
        if (!normalizedLabels.some((label) => normalized.includes(label))) {
            continue;
        }
        for (let offset = 0; offset <= 2 && index + offset < lines.length; offset += 1) {
            const match = lines[index + offset].match(/(\d{1,2}(?:[.,]\d+)?)\s*%/);
            if (match) {
                return `${match[1].replace(',', '.')}%`;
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
    const normalizedLabels = labels.map(normalizeLine).filter(Boolean);
    for (let index = 0; index < lines.length; index += 1) {
        const normalized = normalizeLine(lines[index]);
        if (!normalizedLabels.some((label) => normalized.includes(label))) {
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

function extractCoverages(lines) {
    const found = [];
    for (let index = 0; index < lines.length; index += 1) {
        const raw = lines[index];
        const normalized = normalizeLine(raw);
        if (normalized.length > 130 || normalized.includes('GASTOS MEDICOS MAYORES')) {
            continue;
        }
        if (/^(CARATULA|POLIZA|SEGURO DE|DATOS DE|GASTOS MEDICOS MAYORES)/.test(normalized) && !/\d/.test(normalized)) {
            continue;
        }
        for (const name of COVERAGE_NAMES) {
            if (!normalized.includes(name)) {
                continue;
            }
            if (found.some((coverage) => coverage.key === name)) {
                continue;
            }
            const amountMatch = raw.match(/\$?\s?\d[\d.,]*(?:\s*(?:M\.N\.|MXN|USD|%)|)/i);
            const amount = amountMatch ? cleanFieldValue(amountMatch[0]).slice(0, 80) : '';
            const notes = !amount && /CUBIERTO/i.test(raw)
                ? 'Cubierto'
                : (!amount && /NO APLICA|N\/A/i.test(raw) ? 'No aplica' : '');
            found.push({
                key: name,
                name: name.charAt(0) + name.slice(1).toLowerCase(),
                amount,
                notes,
            });
            break;
        }
        if (found.length >= 8) {
            break;
        }
    }
    return found.map(({ key, ...coverage }) => coverage);
}

function findVehicleDescription(lines) {
    const description = cleanExtractedValue(findLabeledValue(lines, SUBJECT_LABELS.vehicle));
    if (
        description
        && description.length <= 80
        && looksLikeShortField(description)
        && !/^(NOMBRE|DOMICILIO|TIPO|USO|CLAVE|CATEGORIA)/.test(normalizeLine(description))
    ) {
        return description;
    }
    const parts = [
        findLabeledValue(lines, ['MARCA']),
        findLabeledValue(lines, ['MODELO']),
        findLabeledValue(lines, ['AÑO', 'ANIO']),
    ]
        .map((value) => cleanExtractedValue(value))
        .filter((value) => value && looksLikeShortField(value));
    const joined = parts.join(' ');
    return joined.length <= 80 ? joined : '';
}

function buildSubjectList(category, lines, fields) {
    const sourceLines = lines.slice(0, 160);
    const subjects = [];
    if (['auto', 'motorcycle'].includes(category)) {
        addSubject(subjects, 'vehicle', findVehicleDescription(sourceLines));
        addSubject(subjects, 'plate', findValidatedValue(sourceLines, SUBJECT_LABELS.plate, looksLikePlate));
        addSubject(subjects, 'vin', findValidatedValue(sourceLines, SUBJECT_LABELS.vin, looksLikeVin));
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
        addSubject(subjects, 'address', findLabeledValue(sourceLines, SUBJECT_LABELS.address));
        addSubject(subjects, 'activity', findLabeledValue(sourceLines, SUBJECT_LABELS.activity));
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
    const direct = findValidatedValue(
        lines,
        ['NO. POLIZA', 'NUMERO DE POLIZA', 'POLIZA NUMERO', 'POLIZA NO', 'POLIZA:', 'POLIZA'],
        looksLikePolicyNumber,
    );
    if (direct) {
        return direct;
    }
    for (const line of lines) {
        const match = normalizeLine(line).match(/\bPOLIZA\s*[:#-]?\s*([A-Z0-9][A-Z0-9./-]{4,30})\b/);
        if (match && looksLikePolicyNumber(match[1])) {
            return cleanFieldValue(match[1]);
        }
    }
    return '';
}

function findMemberNumber(lines, policyNumber) {
    const labels = [
        'NUMERO DE CERTIFICADO', 'NO. CERTIFICADO', 'CERTIFICADO',
        'NUMERO DE AFILIADO', 'NO. AFILIADO', 'AFILIADO',
        'NUMERO DE CONTRATO', 'NO. CONTRATO', 'CONTRATO',
        'MEMBER ID', 'MIEMBRO',
    ];
    const value = findValidatedValue(lines, labels, (candidate) => {
        return looksLikePolicyNumber(candidate) && candidate !== policyNumber;
    });
    return value;
}

function findAgentName(lines) {
    const value = findValidatedValue(
        lines,
        ['NOMBRE DEL AGENTE', 'AGENTE', 'ASESOR', 'PROMOTOR'],
        (candidate) => looksLikeName(cleanFieldValue(candidate).replace(/^\d{4,}\s+/, '')),
    );
    if (!value) {
        return '';
    }
    const cleaned = cleanFieldValue(value)
        .replace(/^\d{4,}\s+/, '')
        .replace(/\s{2,}/g, ' ');
    return looksLikeName(cleaned) ? cleaned : '';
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

function findEmergencyPhone(lines, allText) {
    const labeled = findPhoneNearLabels(
        lines,
        ['SINIESTRO', 'EMERGENCIA', 'ASISTENCIA', '24 HORAS', '24 HRS', 'LLAMAR AL', 'CENTRAL DE EMERGENCIA', 'LINEA DE ATENCION'],
        { prefer800: true },
    );
    if (labeled) {
        return labeled;
    }
    const phones = [];
    for (const line of lines) {
        phones.push(...(line.match(/(?:\+?\d[\d\s().-]{8,}\d)/g) || []));
    }
    const cleaned = phones.map((phone) => parsePhone(phone)).filter(Boolean);
    return cleaned.find((phone) => phone.replace(/\D/g, '').startsWith('800')) || cleaned[0] || '';
}

export function parseInsuranceText(text, options = {}) {
    const lines = textLines(text);
    const categoryHint = options.categoryHint || 'auto';
    const category = detectCategory(text, categoryHint);

    const providerLabel = cleanExtractedValue(findLabeledValue(lines, ['ASEGURADORA', 'COMPANIA ASEGURADORA', 'INSTITUCION DE SEGUROS']));
    const provider = matchProvider(text) || matchProvider(providerLabel) || cleanFieldValue(providerLabel);

    const product = cleanExtractedValue(findLabeledValue(
        lines,
        ['PLAN DE SEGURO', 'TIPO DE PLAN', 'PLAN CONTRATADO', 'PRODUCTO', 'PAQUETE', 'COBERTURA', 'PLAN'],
    )).slice(0, 120);

    const policyNumber = findPolicyNumber(lines);
    const memberId = findMemberNumber(lines, policyNumber);

    let holder = cleanExtractedValue(findLabeledValue(
        lines,
        ['NOMBRE DEL ASEGURADO', 'ASEGURADO TITULAR', 'ASEGURADO', 'TITULAR', 'PACIENTE'],
    ));
    if (!holder || !looksLikeName(holder)) {
        holder = cleanExtractedValue(findLabeledValue(lines, ['CONTRATANTE']));
    }
    holder = looksLikeName(holder) ? cleanFieldValue(holder) : '';

    const fromRange = findDateNearLabels(lines, [
        'VIGENCIA DESDE', 'DESDE LAS 12', 'FECHA DE INICIO DE VIGENCIA',
        'INICIO DE VIGENCIA', 'VIGENCIA DE', 'DESDE',
    ]);
    const untilRange = findDateNearLabels(lines, [
        'VIGENCIA HASTA', 'HASTA LAS 12', 'FECHA DE FIN DE VIGENCIA',
        'FIN DE VIGENCIA', 'VENCIMIENTO', 'HASTA',
    ]);
    let validFrom = fromRange.start;
    let validUntil = untilRange.start;
    if (!validFrom || !validUntil) {
        const generalRange = findDateNearLabels(lines, ['VIGENCIA']);
        validFrom = validFrom || generalRange.start;
        validUntil = validUntil || generalRange.end;
    }

    const nextPaymentDate = findDateNearLabels(lines, [
        'PROXIMO PAGO', 'SIGUIENTE PAGO', 'FECHA DE PAGO', 'PROXIMO VENCIMIENTO', 'RENOVACION',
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

    const emergencyPhone = findEmergencyPhone(lines, text);
    const assistancePhone = findPhoneNearLabels(
        lines,
        ['ASISTENCIA VIAL', 'ASISTENCIA 24', 'ASISTENCIA', 'GRUA', 'AUXILIO VIAL'],
        { prefer800: true },
    );
    const agentPhone = findPhoneNearLabels(lines, ['AGENTE', 'ASESOR', 'PROMOTOR', 'AJUSTADOR']);
    const agentName = findAgentName(lines);

    const email = parseEmail(text);
    const website = parseWebsite(text);

    const premium = findAmountByPriority(lines, ['PRIMA TOTAL', 'TOTAL A PAGAR', 'PRIMA ANUAL', 'PRIMA NETA', 'PRIMA']);
    const insuredSum = findAmountNearLabels(lines, [
        'SUMA ASEGURADA', 'BENEFICIO MAXIMO', 'LIMITE MAXIMO DE RESPONSABILIDAD',
        'SUMA ASEGURADA TOTAL',
    ]);
    const deductibleAmount = findAmountNearLabels(lines, SUBJECT_LABELS.deductible);
    const coinsurance = findPercentage(lines, SUBJECT_LABELS.coinsurance);
    const coinsuranceCap = findAmountNearLabels(lines, SUBJECT_LABELS.coinsurance_cap);
    const deductible = [
        deductibleAmount,
        coinsurance ? `Coaseguro ${coinsurance}` : '',
        coinsuranceCap ? `Tope ${coinsuranceCap}` : '',
    ].filter(Boolean).join(' · ').slice(0, 120);

    const frequencyValue = findLabeledValue(lines, ['FRECUENCIA DE PAGO', 'FORMA DE PAGO', 'PERIODICIDAD']);
    const paymentFrequency = paymentFrequencyFrom(frequencyValue) || paymentFrequencyFrom(text);
    const currency = currencyFrom(premium) || currencyFrom(insuredSum) || currencyFrom(text) || 'MXN';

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
    const coverages = extractCoverages(lines.slice(0, 160));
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
