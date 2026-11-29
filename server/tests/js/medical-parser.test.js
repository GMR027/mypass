import test from 'node:test';
import assert from 'node:assert/strict';
import { parseMedicalText } from '../../resources/js/medical-parser.js';

test('parses a medical insurance card', () => {
    const text = `
        GNP
        CARNET MEDICO
        Nombre del asegurado: EDGAR GUZMAN
        Fecha de nacimiento: 15/05/1985
        Tipo de sangre: O POSITIVO
        Alergias: penicilina, látex
        Diagnóstico: asma, diabetes
        Aseguradora: GNP
        Plan: Flex Plus
        Póliza: 91260FH12
        Afiliado: 000123456
        Teléfono de la aseguradora: 800 900 1292
        Médico tratante: DR. JUAN PEREZ
        Teléfono del médico: 55 1234 5678
        Clínica: Hospital Ángeles
        Vigencia: 01/01/2026 al 31/12/2026
        Observaciones: usar pulsera de identificación
    `;

    const parsed = parseMedicalText(text);

    assert.equal(parsed.holder, 'EDGAR GUZMAN');
    assert.equal(parsed.birthDate, '1985-05-15');
    assert.equal(parsed.bloodType, 'O+');
    assert.deepEqual(parsed.allergies, ['penicilina', 'látex']);
    assert.deepEqual(parsed.conditions, ['asma', 'diabetes']);
    assert.equal(parsed.insuranceProvider, 'GNP');
    assert.equal(parsed.insurancePlan, 'Flex Plus');
    assert.equal(parsed.insurancePolicy, '91260FH12');
    assert.equal(parsed.insuranceMember, '000123456');
    assert.equal(parsed.insurancePhone, '800 900 1292');
    assert.equal(parsed.doctorName, 'JUAN PEREZ');
    assert.equal(parsed.doctorPhone, '55 1234 5678');
    assert.equal(parsed.doctorClinic, 'Hospital Ángeles');
    assert.equal(parsed.expiresAt, '2026-12-31');
    assert.match(parsed.notes, /pulsera/);
});

test('normalizes negative blood types and does not mix sections', () => {
    const text = `
        CARNET DE SALUD
        PACIENTE: ANA RUIZ
        GRUPO SANGUINEO: AB NEGATIVO
        ALERGIAS: NINGUNA
        PADECIMIENTOS: HIPERTENSION
        ASEGURADORA: MAPFRE
    `;

    const parsed = parseMedicalText(text);

    assert.equal(parsed.holder, 'ANA RUIZ');
    assert.equal(parsed.bloodType, 'AB-');
    assert.deepEqual(parsed.allergies, []);
    assert.deepEqual(parsed.conditions, ['HIPERTENSION']);
    assert.equal(parsed.insuranceProvider, 'MAPFRE');
});
