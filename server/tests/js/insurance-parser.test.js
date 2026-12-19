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

test('parses a multi-column Chubb auto policy', () => {
    const text = `
        Chubb Seguros México, S.A.
        www.chubb.com/mx
        PÓLIZA DE SEGURO PAQUETE SOBRE AUTOMÓVILES Y CAMIONES RESIDENTES
        Póliza: B8 46014535                      Vigencia: Del 07/Dic/2026      12:00 horas al 07/Dic/2027   12:00 horas
        Inciso: 1      Endoso: 226051669         Asegurado: 21783545                    Paquete: INTEGRAL
        Datos del asegurado y/o propietario
        Asegurado: EDGAR JONATHAN GUZMAN MONSALVO
        Propietario/Contratante: EDGAR JONATHAN GUZMAN MONSALVO
        Domicilio: DEL MESON EXT. 381                                                C.P.: 23088
        EL CAMINO REAL                                                    Teléfono: 2217448917
        Datos generales de la póliza
        Póliza anterior: B845013849                      Moneda: NACIONAL Forma de pago: MENSUAL
        Fecha de emisión: 23 DE OCTUBRE DE 2026          Referencia:
        Clave interna del agente: 290886                 Conducto: 0 - JESUS FERMIN NAVARRO RABAGO
        Descripción del vehículo
        Descripción del vehículo*: CLASE C 200 CGI SPORT L4 IMP AUT 4 ABS CA CE PIEL CD CQ CB
                                                              Modelo: 2013          Serie: WDDGF4JB2DA781792
          Marca: MERCEDES BENZ                                Capacidad: 5          Motor: 27186030570871
          Clave vehicular: 01250100226                        Servicio: PARTICULAR  Placas:
                                                              Uso: PRIVADO          Inspección Vehicular Requerida: No
        Desglose de coberturas
        Coberturas amparadas                                                   Suma asegurada        Deducible        Prima
        DAÑOS MATERIALES                                                               E) 150,200.00  A) 5.00 %       3,842.60
        ROBO TOTAL                                                                     E) 150,200.00 A) 10.00 %         214.75
        RESPONSABILIDAD CIVIL POR DAÑOS A TERCEROS                                      2,000,000.00 NO APLICA        1,184.00
        RESPONSABILIDAD CIVIL BIENES                                                       50,000.00 NO APLICA
        RESPONSABILIDAD CIVIL EN USA Y CANADÁ                                             AMPARADA NO APLICA
        GASTOS MÉDICOS OCUPANTES                                                          1,000,000.00 NO APLICA        136.68
        Prima neta                                             7,027.65
        B8231020260712202646014535               Prima total                                            9,820.88
        Página 1 de 2
        Contacto
          Reporte de siniestro:                      Servicio a clientes:                      Solicitar una grúa o asistencia vial:
          Cd. de México: 55 1253 3030                Cd. de México: 55 1253 3939               800 479 4922 o 81 1423 9100
          Monterrey: 81 1253 3030                    Monterrey: 81 1253 3939
          Resto del país: 800 834 3400               Resto del país: 800 712 2828              www.chubb.com/mx/abaauto
          Referencia: B84601453500011                                                       Fecha Límite de Pago: 06/01/2027
    `;

    const parsed = parseInsuranceText(text, { categoryHint: 'auto' });

    assert.equal(parsed.category, 'auto');
    assert.equal(parsed.provider, 'Chubb');
    assert.equal(parsed.product, 'INTEGRAL');
    assert.equal(parsed.policyNumber, 'B846014535');
    assert.equal(parsed.memberId, '');
    assert.equal(parsed.holder, 'EDGAR JONATHAN GUZMAN MONSALVO');
    assert.equal(parsed.validFrom, '2026-12-07');
    assert.equal(parsed.validUntil, '2027-12-07');
    assert.equal(parsed.currency, 'MXN');
    assert.equal(parsed.paymentFrequency, 'monthly');
    assert.equal(parsed.premium, '9,820.88');
    assert.equal(parsed.nextPaymentDate, '2027-01-06');
    assert.equal(parsed.insuredSum, '150,200.00');
    assert.equal(parsed.deductible, '5.00%');
    assert.equal(parsed.emergencyPhone, '800 834 3400');
    assert.equal(parsed.assistancePhone, '800 479 4922');
    assert.equal(parsed.agentName, 'JESUS FERMIN NAVARRO RABAGO');
    assert.equal(parsed.agentPhone, '');
    assert.equal(parsed.website, 'www.chubb.com/mx');
    assert.match(parsed.subject.find((entry) => entry.key === 'vehicle')?.value || '', /^MERCEDES BENZ CLASE C 200 .* 2013$/);
    assert.equal(parsed.subject.find((entry) => entry.key === 'vin')?.value, 'WDDGF4JB2DA781792');
    assert.equal(parsed.subject.find((entry) => entry.key === 'engine')?.value, '27186030570871');
    assert.equal(parsed.subject.find((entry) => entry.key === 'use')?.value, 'PRIVADO');
    assert.equal(parsed.subject.find((entry) => entry.key === 'plate'), undefined);
    assert.ok(parsed.coverages.length >= 5);
    assert.ok(parsed.coverages.some((coverage) => coverage.name.toLowerCase().includes('danos') && coverage.amount === '150,200.00'));
    assert.ok(parsed.coverages.some((coverage) => coverage.name.toLowerCase().includes('danos a terceros') && coverage.amount === '2,000,000.00'));
    assert.ok(parsed.coverages.some((coverage) => coverage.name.toLowerCase().includes('usa y canada') && coverage.notes === 'Amparado'));
});

test('parses an ANA motorcycle policy with compact dates and coverage table', () => {
    const text = `
        Siniestros/Asistencia?: *ANA (*262)
        PÓLIZA DE SEGURO AUTOMÓVILES                                       / 800 911 2627 / 55 5662 2323 / 55 1117 7262
        No. de Póliza:005830638 Inciso No.: 0000                      Endoso: 000000
        R.F.C.: GUME910527L81 No.Cliente: 003120310                   Pague antes de:05/08/2026
        Nombre y Dirección del Contratante y/o Asegurado              Plazo de Pago: 30 días naturales
        EDGAR JONATHAN GUZMAN MONSALVO
        Edad: 35                     Sexo: MASCULINO                                        Duración: 365 Vigencia: a las12 Hrs
        DEL MESON 381                     EL CAMINO REAL C.P.23088 LA PAZ, Fecha de Expedición        Desde          Hasta
        BCS.
                                                                         D 06 M07 A 2026 D06 M07 A 2026 D06 M07 A 2027
        Solicitud:  NUEVA                         Cobertura: RESP.CIVIL           Pagos Subsecuentes     Recargos:            $0.00
        Uso:     PARTICULAR                       Moneda:      NACIONAL           Inicial:         $0.00 Gastos:            $312.00
        Servicio:PARTICULAR                       Forma de pago: Contado          Subsecuente      $0.00 I.V.A.:            $483.89
                                                  Bonificación:   $0.00           Prima Neta:  $2,712.31 Prima Total:     $3,508.20
        Tipo: MOTOS                       Descripción: MP ITALIKA MOTONETA DS 150 149 CC .
        Carga:                            No.Motor: LC157QMJR5064137       Capacidad: 02 PASAJEROS               Modelo: 2024
        Clave: M5001572                   Color:                         Serie: 3SCK1AAFXR1031459                Placas: SD
            Coberturas Amparadas                                   Deducible Límite Máximo de Responsabilidad                 Prima
        3   Responsabilidad Civil Daños a Terceros                              $ 2,000,000
            Responsabilidad Civil Daños a Terceros en sus Bienes                  $ 1,000,000 POR EVENTO                    $369.85
            Responsabilidad Civil Daños a Terceros en sus Personas                $ 1,000,000 POR EVENTO                    $137.49
        4 Gastos Médicos Ocupantes                                             $ 200,000 POR EVENTO                         $610.97
        5 Defensa Juridica y Asistencia Legal                                  AMPARADO                                     $510.00
        14 ANA Asistencia                                                       AMPARADO                                     $575.00
        29 Grúa por Colisión                                                    AMPARADO                                     $220.00
        31 Responsabilidad Civil Catastrófica por Muerte a Terceras Daños
         a Terceros en sus Personas                                             $ 2,000,000                                  $289.00
         N*
        https://www.anaseguros.com.mx/anaweb/verifica_tu_poliza.html?auth=abc
        Las sumas aseguradas de RC Bienes y Personas se sumarán y operan como límite único y combinado
        A.N.A. Compañía de Seguros S.A. de C.V. asegura de conformidad con las Cláusulas de esta póliza
        Canal de Venta, Agente: 17702JESUS FERMIN NAVARRO RABAGO                          Tel.5532716995
        www.anaseguros.com.mx
    `;

    const parsed = parseInsuranceText(text, { categoryHint: 'auto' });

    assert.equal(parsed.category, 'motorcycle');
    assert.equal(parsed.provider, 'ANA Seguros');
    assert.equal(parsed.product, 'RESP.CIVIL');
    assert.equal(parsed.policyNumber, '005830638');
    assert.equal(parsed.holder, 'EDGAR JONATHAN GUZMAN MONSALVO');
    assert.equal(parsed.validFrom, '2026-07-06');
    assert.equal(parsed.validUntil, '2027-07-06');
    assert.equal(parsed.currency, 'MXN');
    assert.equal(parsed.paymentFrequency, 'single');
    assert.equal(parsed.premium, '$3,508.20');
    assert.equal(parsed.nextPaymentDate, '2026-08-05');
    assert.equal(parsed.insuredSum, '$ 2,000,000');
    assert.equal(parsed.emergencyPhone, '800 911 2627');
    assert.equal(parsed.assistancePhone, '800 911 2627');
    assert.equal(parsed.agentName, 'JESUS FERMIN NAVARRO RABAGO');
    assert.equal(parsed.agentPhone, '5532716995');
    assert.equal(parsed.website, 'www.anaseguros.com.mx');
    assert.equal(parsed.subject.find((entry) => entry.key === 'vehicle')?.value, 'MP ITALIKA MOTONETA DS 150 149 CC 2024');
    assert.equal(parsed.subject.find((entry) => entry.key === 'plate')?.value, 'SD');
    assert.equal(parsed.subject.find((entry) => entry.key === 'vin')?.value, '3SCK1AAFXR1031459');
    assert.equal(parsed.subject.find((entry) => entry.key === 'engine')?.value, 'LC157QMJR5064137');
    assert.equal(parsed.subject.find((entry) => entry.key === 'use')?.value, 'PARTICULAR');
    assert.equal(parsed.subject.find((entry) => entry.key === 'color'), undefined);
    assert.equal(parsed.coverages.length, 8);
    assert.equal(parsed.coverages[0].amount, '$ 2,000,000');
    assert.ok(parsed.coverages.some((coverage) => coverage.name.includes('Defensa Juridica') && coverage.notes === 'Amparado'));
    assert.ok(parsed.coverages.some((coverage) => coverage.name.includes('Catastrofica') && coverage.amount === '$ 2,000,000'));
});

test('parses a BestMex tourist vehicle policy from table rows', () => {
    const text = `
        Seguro de Vehículos Turistas en México
        TEST - NOT VALID DOCUMENT Póliza # QU95164
        Inicio de cobertura 02/Dec/2018 - 12:01am CT          Término de cobertura 08/Dec/2018 - 11:59pm CT
        Asegurado Juan Pérez                                  Financiera TMCC
        Veh./Uni.   Año   Marca/Modelo   Número de Serie   Coberturas   Valor US$
        V-1   2010   Toyota Corolla   1NXBU4EE4AZ214617   1,2,3,4,5,6,7   10,000.00
        Coberturas válidas sólo en México                                      Veh./Uni.  Límite US$  Deducible US$
        1 Colisión  Cubre daños a la propiedad o pérdida en exceso del deducible   V-1   10,000   $500
        2 Robo Total  Cubre vehículo robado en exceso del deducible                  V-1   10,000   $1,000
        3 Responsabilidad Civil  Cubre responsabilidad civil a terceros   300,000  Ninguno
        Compañía Mexicana de Seguros, S.A. de C.V. es la compañía aseguradora mexicana.
        contactarnos: service@bestmex.com o llamar al 972-719-4008(EUA)
        REPORTE DE SINIESTROS EN MEXICO LAS 24-hrs: Todo siniestro debe reportarse en México
        01-800-004-9600, (55)5258-2880
        Prima Neta $41.53
        Total Póliza $71.37
    `;

    const parsed = parseInsuranceText(text);

    assert.equal(parsed.category, 'auto');
    assert.equal(parsed.provider, 'Compañía Mexicana de Seguros');
    assert.equal(parsed.product, 'Vehículos Turistas en México');
    assert.equal(parsed.policyNumber, 'QU95164');
    assert.equal(parsed.holder, 'Juan Pérez');
    assert.equal(parsed.validFrom, '2018-12-02');
    assert.equal(parsed.validUntil, '2018-12-08');
    assert.equal(parsed.premium, '$71.37');
    assert.equal(parsed.currency, 'USD');
    assert.equal(parsed.emergencyPhone, '01-800-004-9600');
    assert.equal(parsed.email, 'service@bestmex.com');
    assert.equal(parsed.website, '');
    assert.equal(parsed.deductible, '');
    assert.equal(parsed.subject.find((entry) => entry.key === 'vehicle')?.value, 'Toyota Corolla 2010');
    assert.equal(parsed.subject.find((entry) => entry.key === 'vin')?.value, '1NXBU4EE4AZ214617');
    assert.ok(parsed.coverages.some((coverage) => coverage.name === 'Colision' && coverage.amount === '10,000'));
});

test('parses a Spanish Generali business liability policy', () => {
    const text = `
        GENERALI
        CONDICIONES PARTICULARES
        DEL SEGURO R.C. EMPRESAS Y AUTÓNOMOS
        Póliza: 3R-G-427 001 877 (31-12-2015)
        TOMADOR Y ASEGURADO
        Tomador : CENTRAL SINDICAL INDEPENDIENTE Y DE FUNCIONARIOS          C.I.F.: G79514378
        Asegurado : El mismo
        Póliza : 3R-G-427 001 877
        Periodo de cobertura de la Póliza : desde las 00 horas del día 31-12-2015 hasta las 00 horas del día 31-12-2016. Duración de la Póliza : Anual prorrogable
        Mediador : 427 - 42 346 FERRERES Y SOLE CORREDURIA DE
        Tipo Mediador : Corredor de Seguros
        Telf. Mediador : 915436759                 Fax Mediador : 915447540
        E-mail : FERRERES_B@E2000.ES
        Situación del riesgo C FERNANDO EL SANTO,17,ENTLO 1 Y 2ª 28010 - MADRID
        Actividad: 708010003 CENTRO DE FORMACION PROFESIONAL ver cláusula anexa
        Moneda: EUROS
        SUMA ASEGURADA EN EL CONJUNTO DE LAS GARANTIAS CONTRATADAS:
        POR SINIESTRO ..................................................................... 600 000
        SUBLIMITE SUMA ASEGURADA PARA GASTOS EN CONFLICTO INTERESES ...................... 30 000
    `;

    const parsed = parseInsuranceText(text);

    assert.equal(parsed.category, 'business');
    assert.equal(parsed.provider, 'Generali');
    assert.equal(parsed.product, 'R.C. EMPRESAS Y AUTÓNOMOS');
    assert.equal(parsed.policyNumber, '3R-G-427001877');
    assert.equal(parsed.holder, 'CENTRAL SINDICAL INDEPENDIENTE Y DE FUNCIONARIOS');
    assert.equal(parsed.validFrom, '2015-12-31');
    assert.equal(parsed.validUntil, '2016-12-31');
    assert.equal(parsed.currency, 'EUR');
    assert.equal(parsed.agentName, 'FERRERES Y SOLE');
    assert.equal(parsed.agentPhone, '915436759');
    assert.equal(parsed.email, 'ferreres_b@e2000.es');
    assert.equal(parsed.insuredSum, '600 000');
    assert.match(parsed.subject.find((entry) => entry.key === 'address')?.value || '', /FERNANDO EL SANTO/);
});

test('parses a modern GNP auto policy with table columns', () => {
    const text = `
        GNP SEGUROS                                             SEGURO DE AUTOMÓVILES
        GDF
        Amplia
        No. Póliza 00000694468877
        CONTRATANTE
        Código de Cliente                         Nombre
        0242890522                                Laura Alicia Rojas Sanchez
        Versión 0                 Renovación 0
        Vigencia de la Versión
        Desde las 12 hrs del 09/Oct/2025
        Hasta las 12 hrs del 09/Oct/2026
        Descripción
        Producción nueva
        Detalle de prima
        Prima Neta $5,301.41
        Prima Neta con Descuento $4,771.27
        Importe por Pagar $6,829.35
        VEHÍCULO ASEGURADO
        Descripción FIESTA ST HB STD                    Categoría SUBCOMPACTO
        Serie 9BFBT10N168415958
        Modelo 2006              Placas PAT7002          Motor SIN NUMERO DE MOTOR
        Uso Particular           Procedencia VEHICULOS RESIDENTES
        DESGLOSE DE COBERTURAS Y SERVICIOS AMPARADOS POR LA PÓLIZA
        Descripción                              Suma Asegurada        Deducible
        DAÑOS MATERIALES PÉRDIDA TOTAL                 $49,610          No aplica
        DAÑOS MATERIALES PÉRDIDA PARCIAL               $49,610          $1,488
        CRISTALES                                     AMPARADA           20%
        ROBO TOTAL                                      $49,610          No aplica
        RESPONSABILIDAD CIVIL DAÑOS A TERCEROS       $3,000,000          No aplica
        Total Coberturas y Servicios                  $5,301.41
        Línea GNP 55-5227-9000
        gnp.com.mx
    `;

    const parsed = parseInsuranceText(text);

    assert.equal(parsed.category, 'auto');
    assert.equal(parsed.provider, 'GNP');
    assert.equal(parsed.product, 'Amplia');
    assert.equal(parsed.policyNumber, '00000694468877');
    assert.equal(parsed.holder, 'Laura Alicia Rojas Sanchez');
    assert.equal(parsed.validFrom, '2025-10-09');
    assert.equal(parsed.validUntil, '2026-10-09');
    assert.equal(parsed.premium, '$6,829.35');
    assert.equal(parsed.currency, 'MXN');
    assert.equal(parsed.nextPaymentDate, '');
    assert.equal(parsed.website, 'gnp.com.mx');
    assert.equal(parsed.subject.find((entry) => entry.key === 'vehicle')?.value, 'FIESTA ST HB STD 2006');
    assert.equal(parsed.subject.find((entry) => entry.key === 'plate')?.value, 'PAT7002');
    assert.equal(parsed.subject.find((entry) => entry.key === 'vin')?.value, '9BFBT10N168415958');
    assert.ok(parsed.coverages.some((coverage) => coverage.name.includes('Danos materiales perdida total') && coverage.amount === '$49,610'));
});

test('parses a Thona collective personal accident policy', () => {
    const text = `
        THONA SEGUROS
        PÓLIZA DE SEGURO
        ACCIDENTES PERSONALES COLECTIVO
        NOMBRE DEL CONTRATANTE: UNIVERSIDAD AUTÓNOMA CHAPINGO
        PÓLIZA 17485-01           ALTA 235           AGENTE 2013
        DESDE 01/01/2018 HRS. 12:00       HASTA 31/12/2018 HRS. 12:00
        FECHA DE EMISIÓN 09/01/2018       PLAN TU ESTRELLA PROTEGIDO - B
        GIRO DE LA EMPRESA ACTIVIDADES LABORALES PREPONDERANTES: SERVICIOS EDUCATIVOS
        PRIMA NETA                                        172,988.24
        I.V.A.                                            27,678.12
        PRIMA TOTAL                                       200,666.36
    `;

    const parsed = parseInsuranceText(text);

    assert.equal(parsed.category, 'life');
    assert.equal(parsed.provider, 'Thona Seguros');
    assert.equal(parsed.product, 'TU ESTRELLA PROTEGIDO - B');
    assert.equal(parsed.policyNumber, '17485-01');
    assert.equal(parsed.holder, 'UNIVERSIDAD AUTÓNOMA CHAPINGO');
    assert.equal(parsed.validFrom, '2018-01-01');
    assert.equal(parsed.validUntil, '2018-12-31');
    assert.equal(parsed.premium, '200,666.36');
    assert.equal(parsed.currency, 'MXN');
});

test('parses an AXA auto quote without inventing a policy number or holder', () => {
    const text = `
        AXA reinventando los seguros
        Agente
        MARIA CRISTINA CARRERA ORTIZ
        Datos del cliente
        Nombre                                 COTIZACIÓN AUTOS INDIVIDUAL PVA
        R.F.C.                                 ABCD123456789
        Tipo de Persona:                       Física
        Datos del vehículo
        Marca:                                 VOLKSWAGEN
        Modelo:                                2012
        Descripción:                           8-150 WORKER TANDEM
        Uso:                                   Normal
        Tipo de plan:                          Amplia
        Fecha de inicio:                       01/10/2021
        Fecha de fin:                          01/10/2022
        Moneda:                                Pesos
        Folio de cotización:                   AA13153127
        Prima total anual                      31,986.85
        Coberturas                             Suma asegurada             Deducible
        Daños Materiales                       VALOR COMERCIAL AL 110 %   38,819.00
        Rotura de Cristales                    Amparada                   20%
        Robo Total                             VALOR COMERCIAL AL 110 %   77,638.00
        Responsabilidad Civil por Daños a Terceros   2,000,000.00
        Observaciones
        Esta cotización sólo es ilustrativa, no es válida como póliza.
        AXA Seguros, S.A. de C.V. Tels. (55) 5169 1000 • 800 900 1292 • axa.mx
    `;

    const parsed = parseInsuranceText(text);

    assert.equal(parsed.category, 'auto');
    assert.equal(parsed.provider, 'AXA');
    assert.equal(parsed.product, 'Amplia');
    assert.equal(parsed.policyNumber, '');
    assert.equal(parsed.holder, '');
    assert.equal(parsed.validFrom, '2021-10-01');
    assert.equal(parsed.validUntil, '2022-10-01');
    assert.equal(parsed.agentName, 'MARIA CRISTINA CARRERA ORTIZ');
    assert.equal(parsed.premium, '31,986.85');
    assert.equal(parsed.currency, 'MXN');
    assert.equal(parsed.website, 'axa.mx');
    assert.equal(parsed.subject.find((entry) => entry.key === 'vehicle')?.value, 'VOLKSWAGEN 8-150 WORKER TANDEM 2012');
    assert.equal(parsed.coverages.find((coverage) => coverage.name === 'Danos Materiales')?.amount, 'VALOR COMERCIAL AL 110 %');
});

test('does not invent data from a blank Seguros Mundial application form', () => {
    const text = `
        seguros mundial               tu compañía siempre               vida mundial
        SOLICITUD INDIVIDUAL PARA SEGURO VIDA GRUPO DEUDORES
        Nombre y Razón                                   Identificación                                   NIT
        II INFORMACIÓN PERSONAL DEL ASEGURADO
        Crédito No.            Valor Capital            Tipo de Documento                               Número Documento
        Primer Apellido        Segundo Apellido         Nombres                                          Peso   Estatura
        Sexo                   Fecha de Nacimiento      Edad     Ocupación Actual                        Estado Civil
        FIRMA DEL ASEGURADO                         CIUDAD Y FECHA                         HUELLA
    `;

    const parsed = parseInsuranceText(text);

    assert.equal(parsed.category, 'life');
    assert.equal(parsed.provider, 'Seguros Mundial');
    assert.equal(parsed.product, 'VIDA GRUPO DEUDORES');
    assert.equal(parsed.policyNumber, '');
    assert.equal(parsed.holder, '');
    assert.equal(parsed.validFrom, '');
    assert.equal(parsed.premium, '');
    assert.equal(parsed.emergencyPhone, '');
});

test('parses a cropped auto policy without inventing missing header data', () => {
    const text = `
        Datos del asegurado y/o propietario
        Asegurado: DANIEL IBARRA LOPEZ
        Propietario/Contratante: DANIEL IBARRA LOPEZ
        Póliza anterior:                          Moneda: NACIONAL          Forma de pago: TRIMESTRAL G/R
        Clave interna del agente: 142454          Conducto: 0 - DANIEL IBARRA LOPEZ
        Descripción del vehículo
        Descripción del vehículo*: VOLKSWAGEN JETTA 4P 5 OCUP STD
        Marca: VOLKSWAGEN                          Modelo: 1991
        Uso: PRIVADO
        Desglose de coberturas
        Coberturas amparadas                       Suma asegurada        Deducible        Prima
        DAÑOS MATERIALES                           E) 36,000.00          A) 3.00 %        888.50
        ROBO TOTAL                                 E) 36,000.00          A) 5.00 %        282.07
        RESPONSABILIDAD CIVIL POR DAÑOS A TERCEROS 3,000,000.00          NO APLICA        1,899.43
        Prima total                                6,685.31
    `;

    const parsed = parseInsuranceText(text);

    assert.equal(parsed.category, 'auto');
    assert.equal(parsed.provider, '');
    assert.equal(parsed.product, '');
    assert.equal(parsed.policyNumber, '');
    assert.equal(parsed.holder, 'DANIEL IBARRA LOPEZ');
    assert.equal(parsed.agentName, 'DANIEL IBARRA LOPEZ');
    assert.equal(parsed.validFrom, '');
    assert.equal(parsed.validUntil, '');
    assert.equal(parsed.premium, '6,685.31');
    assert.equal(parsed.currency, 'MXN');
    assert.equal(parsed.paymentFrequency, 'quarterly');
    assert.equal(parsed.deductible, '3.00%');
    assert.equal(parsed.insuredSum, '36,000.00');
    assert.equal(parsed.subject.find((entry) => entry.key === 'vehicle')?.value, 'VOLKSWAGEN JETTA 4P 5 OCUP STD 1991');
    assert.equal(parsed.subject.find((entry) => entry.key === 'use')?.value, 'PRIVADO');
    assert.ok(parsed.coverages.some((coverage) => coverage.name === 'Danos materiales' && coverage.amount === '36,000.00'));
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
