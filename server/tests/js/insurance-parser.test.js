import test from 'node:test';
import assert from 'node:assert/strict';
import { parseInsuranceText } from '../../resources/js/insurance-parser.js';

test('parses a Mexican auto policy', () => {
    const text = `
        GRUPO NACIONAL PROVINCIAL
        CARATULA DE POLIZA
        SEGURO DE AUTOMOVILES
        DATOS DE LA POLIZA
        No. Póliza: 1234567890
        Cobertura: AMPLIA
        Forma de pago: ANUAL
        Vigencia desde las 12:00 hrs. del: 01/02/2026
        Prima total: $ 9,850.00 M.N.
        Vigencia hasta las 12:00 hrs. del: 01/02/2027
        DATOS DEL ASEGURADO (Propietario del vehículo)
        Nombre: JUAN PEREZ LOPEZ
        DATOS DEL VEHICULO ASEGURADO
        Descripción: NISSAN VERSA 2020
        Placas: ABC-123-A
        Serie: 3N1CN7AD3JK392641
        Motor: HR16DE123456
        Color: BLANCO
        Uso: PARTICULAR
        Coberturas Límite Máximo de Responsabilidad Deducibles Prima
        DAÑOS MATERIALES $ 250,000 5%
        ROBO TOTAL $ 250,000 10%
        RESPONSABILIDAD CIVIL $ 3,000,000
        En caso de siniestro llamar al 800 900 1292
    `;

    const parsed = parseInsuranceText(text, { categoryHint: 'auto' });

    assert.equal(parsed.category, 'auto');
    assert.equal(parsed.provider, 'GNP');
    assert.equal(parsed.policyNumber, '1234567890');
    assert.equal(parsed.holder, 'JUAN PEREZ LOPEZ');
    assert.equal(parsed.validFrom, '2026-02-01');
    assert.equal(parsed.validUntil, '2027-02-01');
    assert.equal(parsed.premium, '$ 9,850.00 M.N.');
    assert.equal(parsed.currency, 'MXN');
    assert.equal(parsed.emergencyPhone, '800 900 1292');
    assert.equal(parsed.subject.find((entry) => entry.key === 'vehicle')?.value, 'NISSAN VERSA 2020');
    assert.equal(parsed.subject.find((entry) => entry.key === 'plate')?.value, 'ABC-123-A');
    assert.equal(parsed.subject.find((entry) => entry.key === 'vin')?.value, '3N1CN7AD3JK392641');
    assert.ok(parsed.coverages.some((coverage) => coverage.name.toLowerCase().includes('danos')));
    assert.ok(parsed.confidence > 0.5);
});

test('parses major medical policy fields and coinsurance', () => {
    const text = `
        AXA SEGUROS
        GASTOS MEDICOS MAYORES
        Carátula de póliza
        Póliza
        91260FH12
        Tipo de plan: Flex Plus
        Fecha de inicio de vigencia: 08/11/2017
        Fecha de fin de vigencia: 08/11/2018
        Frecuencia de pago: Trimestral
        Suma Asegurada: $ 100,000,000 M.N.
        Deducible: $ 9,000 M.N.
        Coaseguro: 10 %
        Tope de Coaseguro: $ 35,000 M.N.
        Gama Hospitalaria: Diamante
        Tipo de Red: Abierta
        En caso de siniestro llamar al 800 900 1292
    `;

    const parsed = parseInsuranceText(text, { categoryHint: 'health' });

    assert.equal(parsed.category, 'major_medical');
    assert.equal(parsed.provider, 'AXA');
    assert.equal(parsed.policyNumber, '91260FH12');
    assert.equal(parsed.product, 'Flex Plus');
    assert.equal(parsed.validFrom, '2017-11-08');
    assert.equal(parsed.validUntil, '2018-11-08');
    assert.equal(parsed.paymentFrequency, 'quarterly');
    assert.equal(parsed.insuredSum, '$ 100,000,000 M.N.');
    assert.match(parsed.deductible, /9,000/);
    assert.match(parsed.deductible, /10%/);
    assert.equal(parsed.emergencyPhone, '800 900 1292');
    assert.equal(parsed.subject.find((entry) => entry.key === 'network')?.value, 'Diamante');
});

test('prefers the total premium and extracts life beneficiaries', () => {
    const text = `
        MAPFRE
        SEGURO DE VIDA INDIVIDUAL
        Póliza Número: 123456789
        Asegurado: MARIA LOPEZ
        Vigencia Desde las 12:00 hrs. de: 01/03/2026
        Hasta las 12:00 hrs. de: 01/03/2027
        Clave de Agente: 000123
        Nombre del Agente: CARLOS RAMIREZ
        Forma de Pago: ANUAL
        Prima Neta: $ 10,000.00
        Prima Total: $ 11,600.00
        Plan de Seguro: VIDA PLUS
        Suma Asegurada: $ 1,000,000.00
        Designación de los Beneficiarios
        NOMBRE PARENTESCO % PARTICIPACIÓN
        ANA LOPEZ HIJA 100%
    `;

    const parsed = parseInsuranceText(text);

    assert.equal(parsed.category, 'life');
    assert.equal(parsed.provider, 'MAPFRE');
    assert.equal(parsed.premium, '$ 11,600.00');
    assert.equal(parsed.agentName, 'CARLOS RAMIREZ');
    assert.equal(parsed.insuredSum, '$ 1,000,000.00');
    assert.match(parsed.subject.find((entry) => entry.key === 'beneficiaries')?.value || '', /ANA LOPEZ/);
});

test('parses a home policy and does not invent a policy number', () => {
    const text = `
        SEGURO DE HOGAR
        Datos del inmueble asegurado
        Dirección: AV. REFORMA 123, CDMX
        Tipo de inmueble: CASA HABITACION
        Contenido asegurado: $ 500,000
        Vigencia: 01/01/2026 al 01/01/2027
        En caso de siniestro llamar al (55) 1234 5678
    `;

    const parsed = parseInsuranceText(text, { categoryHint: 'home' });

    assert.equal(parsed.category, 'home');
    assert.equal(parsed.policyNumber, '');
    assert.match(parsed.subject.find((entry) => entry.key === 'address')?.value || '', /REFORMA 123/);
    assert.equal(parsed.subject.find((entry) => entry.key === 'property_type')?.value, 'CASA HABITACION');
    assert.equal(parsed.validFrom, '2026-01-01');
    assert.equal(parsed.validUntil, '2027-01-01');
});
