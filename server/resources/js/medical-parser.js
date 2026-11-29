import {
    cleanExtractedValue,
    cleanFieldValue,
    confidenceFor,
    findDateNearLabels,
    findLabeledValue,
    findPhoneNearLabels,
    matchProvider,
    normalizeLine,
    normalizeText,
    parsePhone,
    textLines,
} from './document-fields.js';

function looksLikeName(value) {
    const text = cleanFieldValue(value);
    if (text.length < 4 || text.length > 90 || /\d/.test(text)) {
        return false;
    }
    return /[A-ZÁÉÍÓÚÜÑ]/i.test(text)
        && !/^(NOMBRE|DOMICILIO|DIRECCION|TITULAR|ASEGURADO|PACIENTE|RFC|CURP|TEL|TELEFONO)$/.test(normalizeLine(text));
}

function looksLikePolicyNumber(value) {
    const clean = cleanFieldValue(value).replace(/\s+/g, '');
    return clean.length >= 5
        && clean.length <= 32
        && /[0-9]/.test(clean)
        && /^[A-Z0-9][A-Z0-9./-]*$/i.test(clean);
}

function findValidated(lines, labels, validator, options = {}) {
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

function parseList(lines, labels, maxLines = 1) {
    const normalizedLabels = labels.map(normalizeLine).filter(Boolean);
    for (let index = 0; index < lines.length; index += 1) {
        const normalized = normalizeLine(lines[index]);
        if (!normalizedLabels.some((label) => normalized.includes(label))) {
            continue;
        }
        const direct = findLabeledValue([lines[index]], labels, { allowNextLine: false });
        const values = [];
        if (direct) {
            values.push(...direct.split(/[,;|]/));
        }
        for (let next = index + 1; next < lines.length && next <= index + maxLines; next += 1) {
            const candidate = lines[next].trim();
            if (
                !candidate
                || candidate.endsWith(':')
                || /^(ALERGIAS|DIAGNOSTICOS|DIAGNOSTICO|PADECIMIENTOS|CONDICIONES|ASEGURADORA|SEGURO|PLAN|POLIZA|AFILIADO|CERTIFICADO|TELEFONO|MEDICO|CLINICA|HOSPITAL|VIGENCIA|OBSERVACIONES|NOTAS)/.test(normalizeLine(candidate))
            ) {
                break;
            }
            values.push(...candidate.split(/[,;|]/));
        }
        const cleaned = values
            .map((value) => cleanExtractedValue(value))
            .filter((value) => value.length >= 2 && value.length <= 80 && !/^NINGUNA?$|^NO APLICA$|^N\/A$/i.test(value));
        if (cleaned.length > 0) {
            return [...new Set(cleaned)].slice(0, 8);
        }
    }
    return [];
}

function parseBloodType(value) {
    const normalized = normalizeText(value).replace(/\s+/g, ' ');
    const match = normalized.match(/\b(AB|A|B|O)\s*(POSITIVO|NEGATIVO|\+|-)\b/);
    if (!match) {
        return '';
    }
    const group = match[1];
    const rh = ['POSITIVO', '+'].includes(match[2]) ? '+' : '-';
    return `${group}${rh}`;
}

function findSectionText(lines, labels, maxLines = 4) {
    const normalizedLabels = labels.map(normalizeLine).filter(Boolean);
    for (let index = 0; index < lines.length; index += 1) {
        const normalized = normalizeLine(lines[index]);
        if (!normalizedLabels.some((label) => normalized.includes(label))) {
            continue;
        }
        const direct = findLabeledValue([lines[index]], labels, { allowNextLine: false });
        const collected = direct ? [direct] : [];
        for (let next = index + 1; next < lines.length && next <= index + maxLines; next += 1) {
            const candidate = lines[next].trim();
            if (!candidate || candidate.endsWith(':') || /^(NOTAS|OBSERVACIONES|SEGURO|MEDICO|CONTACTO|VIGENCIA)/.test(normalizeLine(candidate))) {
                break;
            }
            collected.push(candidate);
        }
        if (collected.length > 0) {
            return cleanFieldValue(collected.join(' ')).slice(0, 1000);
        }
    }
    return '';
}

export function parseMedicalText(text) {
    const lines = textLines(text);

    let holder = cleanExtractedValue(findLabeledValue(
        lines,
        ['NOMBRE DEL ASEGURADO', 'ASEGURADO TITULAR', 'TITULAR', 'PACIENTE', 'NOMBRE DEL PACIENTE'],
    ));
    holder = looksLikeName(holder) ? cleanFieldValue(holder) : '';

    const birthDate = findDateNearLabels(lines, [
        'FECHA DE NACIMIENTO', 'F. NACIMIENTO', 'NACIMIENTO',
    ]).start;

    const bloodType = parseBloodType(findLabeledValue(
        lines,
        ['TIPO DE SANGRE', 'GRUPO SANGUINEO', 'GRUPO SANGÜÍNEO', 'RH', 'SANGRE'],
    ));

    const allergies = parseList(lines, ['ALERGIAS', 'ALERGIA']);
    const conditions = parseList(lines, ['DIAGNOSTICOS', 'DIAGNOSTICO', 'PADECIMIENTOS', 'CONDICIONES', 'ENFERMEDADES']);

    const providerLabel = cleanExtractedValue(findLabeledValue(lines, ['ASEGURADORA', 'SEGURO MEDICO', 'COMPANIA ASEGURADORA']));
    const provider = matchProvider(text) || matchProvider(providerLabel) || cleanFieldValue(providerLabel);
    const plan = cleanExtractedValue(findLabeledValue(lines, ['PLAN DE SALUD', 'PLAN', 'COBERTURA'])).slice(0, 120);
    const policyNumber = findValidated(lines, ['NO. POLIZA', 'NUMERO DE POLIZA', 'POLIZA'], looksLikePolicyNumber);
    const memberId = findValidated(
        lines,
        ['NUMERO DE AFILIADO', 'NO. AFILIADO', 'AFILIADO', 'CERTIFICADO', 'NUMERO DE EMPLEADO'],
        looksLikePolicyNumber,
    );

    let insurancePhone = findPhoneNearLabels(
        lines,
        ['SINIESTRO', 'EMERGENCIA', 'ASISTENCIA', 'LLAMAR AL', 'TELEFONO DE LA ASEGURADORA'],
        { prefer800: true },
    );
    if (!insurancePhone) {
        insurancePhone = lines.map((line) => parsePhone(line)).find(Boolean) || '';
    }

    const doctorName = findValidated(lines, [
        'MEDICO TRATANTE', 'NOMBRE DEL MEDICO', 'MEDICO DE CABECERA', 'DOCTOR',
    ], looksLikeName) || findValidated(lines, ['MEDICO'], looksLikeName, { allowNextLine: false });
    const doctorPhone = findPhoneNearLabels(lines, [
        'TELEFONO DEL MEDICO', 'TEL. MEDICO', 'TEL MEDICO', 'CONSULTORIO',
    ]);
    const doctorClinic = cleanExtractedValue(findLabeledValue(lines, [
        'CLINICA U HOSPITAL', 'HOSPITAL', 'CLINICA', 'CENTRO MEDICO',
    ]));

    const expiryRange = findDateNearLabels(lines, [
        'VALIDO HASTA', 'FECHA DE VENCIMIENTO', 'VENCIMIENTO', 'VIGENCIA',
    ]);
    const expiresAt = expiryRange.end || expiryRange.start;

    const notes = findSectionText(lines, ['OBSERVACIONES', 'NOTAS'], 4);

    const fields = {
        holder,
        birthDate,
        bloodType,
        allergies,
        conditions,
        insuranceProvider: provider,
        insurancePlan: plan,
        insurancePolicy: policyNumber,
        insuranceMember: memberId,
        insurancePhone,
        doctorName: looksLikeName(doctorName) ? cleanExtractedValue(doctorName).replace(/^(DR|DRA)\.?\s+/i, '') : '',
        doctorPhone,
        doctorClinic: cleanFieldValue(doctorClinic),
        expiresAt,
        notes,
        title: provider ? `Carnet médico · ${provider}` : '',
    };

    const detectedFields = Object.entries(fields)
        .filter(([key, value]) => key !== 'title' && (Array.isArray(value) ? value.length > 0 : String(value ?? '').trim()))
        .length;

    return {
        ...fields,
        confidence: confidenceFor([
            holder,
            birthDate,
            bloodType,
            allergies.join(' '),
            conditions.join(' '),
            provider,
            plan,
            policyNumber,
            memberId,
            insurancePhone,
            doctorName,
            doctorPhone,
            doctorClinic,
            expiresAt,
        ]),
        detectedFields,
    };
}
