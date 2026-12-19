package app.mypass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InsuranceParserTest {
    @Test
    fun parses_a_mexican_auto_policy() {
        val text = """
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
        """.trimIndent()

        val parsed = InsuranceParser.parse(text, categoryHint = "auto")

        assertEquals("auto", parsed.category)
        assertEquals("GNP", parsed.provider)
        assertEquals("1234567890", parsed.policyNumber)
        assertEquals("JUAN PEREZ LOPEZ", parsed.holder)
        assertEquals("2026-02-01", parsed.validFrom)
        assertEquals("2027-02-01", parsed.validUntil)
        assertEquals("$ 9,850.00 M.N.", parsed.premium)
        assertEquals("MXN", parsed.currency)
        assertEquals("800 900 1292", parsed.emergencyPhone)
        assertEquals("NISSAN VERSA 2020", parsed.subject.first { it.key == "vehicle" }.value)
        assertEquals("ABC-123-A", parsed.subject.first { it.key == "plate" }.value)
        assertEquals("3N1CN7AD3JK392641", parsed.subject.first { it.key == "vin" }.value)
        assertTrue(parsed.coverages.any { it.name.lowercase().contains("danos") })
        assertTrue(parsed.confidence > 0.5f)
    }

    @Test
    fun parses_major_medical_policy_fields_and_coinsurance() {
        val text = """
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
        """.trimIndent()

        val parsed = InsuranceParser.parse(text, categoryHint = "health")

        assertEquals("major_medical", parsed.category)
        assertEquals("AXA", parsed.provider)
        assertEquals("91260FH12", parsed.policyNumber)
        assertEquals("Flex Plus", parsed.product)
        assertEquals("2017-11-08", parsed.validFrom)
        assertEquals("2018-11-08", parsed.validUntil)
        assertEquals("quarterly", parsed.paymentFrequency)
        assertEquals("$ 100,000,000 M.N.", parsed.insuredSum)
        assertTrue(parsed.deductible.contains("9,000"))
        assertTrue(parsed.deductible.contains("10%"))
        assertEquals("800 900 1292", parsed.emergencyPhone)
        assertEquals("Diamante", parsed.subject.first { it.key == "network" }.value)
    }

    @Test
    fun prefers_total_premium_and_extracts_life_beneficiaries() {
        val text = """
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
        """.trimIndent()

        val parsed = InsuranceParser.parse(text)

        assertEquals("life", parsed.category)
        assertEquals("MAPFRE", parsed.provider)
        assertEquals("$ 11,600.00", parsed.premium)
        assertEquals("CARLOS RAMIREZ", parsed.agentName)
        assertEquals("$ 1,000,000.00", parsed.insuredSum)
        assertTrue(parsed.subject.first { it.key == "beneficiaries" }.value.contains("ANA LOPEZ"))
    }

    @Test
    fun parses_multi_column_chubb_auto_policy() {
        val text = """
            Chubb Seguros México, S.A.
            www.chubb.com/mx
            PÓLIZA DE SEGURO PAQUETE SOBRE AUTOMÓVILES Y CAMIONES RESIDENTES
            Póliza: B8 46014535                      Vigencia: Del 07/Dic/2026      12:00 horas al 07/Dic/2027   12:00 horas
            Inciso: 1      Endoso: 226051669         Asegurado: 21783545                    Paquete: INTEGRAL
            Asegurado: EDGAR JONATHAN GUZMAN MONSALVO
            Propietario/Contratante: EDGAR JONATHAN GUZMAN MONSALVO
            Domicilio: DEL MESON EXT. 381                                                C.P.: 23088
            Póliza anterior: B845013849                      Moneda: NACIONAL Forma de pago: MENSUAL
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
        """.trimIndent()

        val parsed = InsuranceParser.parse(text, categoryHint = "auto")

        assertEquals("auto", parsed.category)
        assertEquals("Chubb", parsed.provider)
        assertEquals("INTEGRAL", parsed.product)
        assertEquals("B846014535", parsed.policyNumber)
        assertEquals("", parsed.memberId)
        assertEquals("EDGAR JONATHAN GUZMAN MONSALVO", parsed.holder)
        assertEquals("2026-12-07", parsed.validFrom)
        assertEquals("2027-12-07", parsed.validUntil)
        assertEquals("MXN", parsed.currency)
        assertEquals("monthly", parsed.paymentFrequency)
        assertEquals("9,820.88", parsed.premium)
        assertEquals("2027-01-06", parsed.nextPaymentDate)
        assertEquals("150,200.00", parsed.insuredSum)
        assertEquals("5.00%", parsed.deductible)
        assertEquals("800 834 3400", parsed.emergencyPhone)
        assertEquals("800 479 4922", parsed.assistancePhone)
        assertEquals("JESUS FERMIN NAVARRO RABAGO", parsed.agentName)
        assertEquals("", parsed.agentPhone)
        assertEquals("www.chubb.com/mx", parsed.website)
        assertTrue(parsed.subject.first { it.key == "vehicle" }.value.startsWith("MERCEDES BENZ CLASE C 200 "))
        assertTrue(parsed.subject.first { it.key == "vehicle" }.value.endsWith(" 2013"))
        assertEquals("WDDGF4JB2DA781792", parsed.subject.first { it.key == "vin" }.value)
        assertEquals("27186030570871", parsed.subject.first { it.key == "engine" }.value)
        assertEquals("PRIVADO", parsed.subject.first { it.key == "use" }.value)
        assertTrue(parsed.subject.none { it.key == "plate" })
        assertTrue(parsed.coverages.size >= 5)
        assertTrue(parsed.coverages.any { it.name.lowercase().contains("danos") && it.amount == "150,200.00" })
        assertTrue(parsed.coverages.any { it.name.lowercase().contains("danos a terceros") && it.amount == "2,000,000.00" })
        assertTrue(parsed.coverages.any { it.name.lowercase().contains("usa y canada") && it.notes == "Amparado" })
    }

    @Test
    fun parses_ana_motorcycle_policy_with_compact_dates() {
        val text = """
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
            Solicitud:  NUEVA                         Cobertura: RESP.CIVIL           Pagos Subsecuentes     Recargos:            ${'$'}0.00
            Uso:     PARTICULAR                       Moneda:      NACIONAL           Inicial:         ${'$'}0.00 Gastos:            ${'$'}312.00
            Servicio:PARTICULAR                       Forma de pago: Contado          Subsecuente      ${'$'}0.00 I.V.A.:            ${'$'}483.89
                                                      Bonificación:   ${'$'}0.00           Prima Neta:  ${'$'}2,712.31 Prima Total:     ${'$'}3,508.20
            Tipo: MOTOS                       Descripción: MP ITALIKA MOTONETA DS 150 149 CC .
            Carga:                            No.Motor: LC157QMJR5064137       Capacidad: 02 PASAJEROS               Modelo: 2024
            Clave: M5001572                   Color:                         Serie: 3SCK1AAFXR1031459                Placas: SD
                Coberturas Amparadas                                   Deducible Límite Máximo de Responsabilidad                 Prima
            3   Responsabilidad Civil Daños a Terceros                              ${'$'} 2,000,000
                Responsabilidad Civil Daños a Terceros en sus Bienes                  ${'$'} 1,000,000 POR EVENTO                    ${'$'}369.85
                Responsabilidad Civil Daños a Terceros en sus Personas                ${'$'} 1,000,000 POR EVENTO                    ${'$'}137.49
            4 Gastos Médicos Ocupantes                                             ${'$'} 200,000 POR EVENTO                         ${'$'}610.97
            5 Defensa Juridica y Asistencia Legal                                  AMPARADO                                     ${'$'}510.00
            14 ANA Asistencia                                                       AMPARADO                                     ${'$'}575.00
            29 Grúa por Colisión                                                    AMPARADO                                     ${'$'}220.00
            31 Responsabilidad Civil Catastrófica por Muerte a Terceras Daños
             a Terceros en sus Personas                                             ${'$'} 2,000,000                                  ${'$'}289.00
             N*
            https://www.anaseguros.com.mx/anaweb/verifica_tu_poliza.html?auth=abc
            Las sumas aseguradas de RC Bienes y Personas se sumarán y operan como límite único y combinado
            A.N.A. Compañía de Seguros S.A. de C.V. asegura de conformidad con las Cláusulas de esta póliza
            Canal de Venta, Agente: 17702JESUS FERMIN NAVARRO RABAGO                          Tel.5532716995
            www.anaseguros.com.mx
        """.trimIndent()

        val parsed = InsuranceParser.parse(text, categoryHint = "auto")

        assertEquals("motorcycle", parsed.category)
        assertEquals("ANA Seguros", parsed.provider)
        assertEquals("RESP.CIVIL", parsed.product)
        assertEquals("005830638", parsed.policyNumber)
        assertEquals("EDGAR JONATHAN GUZMAN MONSALVO", parsed.holder)
        assertEquals("2026-07-06", parsed.validFrom)
        assertEquals("2027-07-06", parsed.validUntil)
        assertEquals("MXN", parsed.currency)
        assertEquals("single", parsed.paymentFrequency)
        assertEquals("${'$'}3,508.20", parsed.premium)
        assertEquals("2026-08-05", parsed.nextPaymentDate)
        assertEquals("${'$'} 2,000,000", parsed.insuredSum)
        assertEquals("800 911 2627", parsed.emergencyPhone)
        assertEquals("800 911 2627", parsed.assistancePhone)
        assertEquals("JESUS FERMIN NAVARRO RABAGO", parsed.agentName)
        assertEquals("5532716995", parsed.agentPhone)
        assertEquals("www.anaseguros.com.mx", parsed.website)
        assertEquals("MP ITALIKA MOTONETA DS 150 149 CC 2024", parsed.subject.first { it.key == "vehicle" }.value)
        assertEquals("SD", parsed.subject.first { it.key == "plate" }.value)
        assertEquals("3SCK1AAFXR1031459", parsed.subject.first { it.key == "vin" }.value)
        assertEquals("LC157QMJR5064137", parsed.subject.first { it.key == "engine" }.value)
        assertEquals("PARTICULAR", parsed.subject.first { it.key == "use" }.value)
        assertTrue(parsed.subject.none { it.key == "color" })
        assertEquals(8, parsed.coverages.size)
        assertEquals("${'$'} 2,000,000", parsed.coverages.first().amount)
        assertTrue(parsed.coverages.any { it.name.contains("Defensa Juridica") && it.notes == "Amparado" })
        assertTrue(parsed.coverages.any { it.name.contains("Catastrofica") && it.amount == "${'$'} 2,000,000" })
    }

    @Test
    fun parses_bestmex_tourist_vehicle_policy() {
        val text = """
            Seguro de Vehículos Turistas en México
            TEST - NOT VALID DOCUMENT Póliza # QU95164
            Inicio de cobertura 02/Dec/2018 - 12:01am CT          Término de cobertura 08/Dec/2018 - 11:59pm CT
            Asegurado Juan Pérez                                  Financiera TMCC
            Veh./Uni.   Año   Marca/Modelo   Número de Serie   Coberturas   Valor US$
            V-1   2010   Toyota Corolla   1NXBU4EE4AZ214617   1,2,3,4,5,6,7   10,000.00
            Coberturas válidas sólo en México                                      Veh./Uni.  Límite US$  Deducible US$
            1 Colisión  Cubre daños a la propiedad o pérdida en exceso del deducible   V-1   10,000   ${'$'}500
            2 Robo Total  Cubre vehículo robado en exceso del deducible                  V-1   10,000   ${'$'}1,000
            3 Responsabilidad Civil  Cubre responsabilidad civil a terceros   300,000  Ninguno
            Compañía Mexicana de Seguros, S.A. de C.V. es la compañía aseguradora mexicana.
            contactarnos: service@bestmex.com o llamar al 972-719-4008(EUA)
            REPORTE DE SINIESTROS EN MEXICO LAS 24-hrs: Todo siniestro debe reportarse en México
            01-800-004-9600, (55)5258-2880
            Prima Neta ${'$'}41.53
            Total Póliza ${'$'}71.37
        """.trimIndent()

        val parsed = InsuranceParser.parse(text)

        assertEquals("auto", parsed.category)
        assertEquals("Compañía Mexicana de Seguros", parsed.provider)
        assertEquals("Vehículos Turistas en México", parsed.product)
        assertEquals("QU95164", parsed.policyNumber)
        assertEquals("Juan Pérez", parsed.holder)
        assertEquals("2018-12-02", parsed.validFrom)
        assertEquals("2018-12-08", parsed.validUntil)
        assertEquals("${'$'}71.37", parsed.premium)
        assertEquals("USD", parsed.currency)
        assertEquals("01-800-004-9600", parsed.emergencyPhone)
        assertEquals("service@bestmex.com", parsed.email)
        assertEquals("", parsed.website)
        assertEquals("", parsed.deductible)
        assertEquals("Toyota Corolla 2010", parsed.subject.first { it.key == "vehicle" }.value)
        assertEquals("1NXBU4EE4AZ214617", parsed.subject.first { it.key == "vin" }.value)
        assertTrue(parsed.coverages.any { it.name == "Colision" && it.amount == "10,000" })
    }

    @Test
    fun parses_generali_business_liability_policy() {
        val text = """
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
        """.trimIndent()

        val parsed = InsuranceParser.parse(text)

        assertEquals("business", parsed.category)
        assertEquals("Generali", parsed.provider)
        assertEquals("R.C. EMPRESAS Y AUTÓNOMOS", parsed.product)
        assertEquals("3R-G-427001877", parsed.policyNumber)
        assertEquals("CENTRAL SINDICAL INDEPENDIENTE Y DE FUNCIONARIOS", parsed.holder)
        assertEquals("2015-12-31", parsed.validFrom)
        assertEquals("2016-12-31", parsed.validUntil)
        assertEquals("EUR", parsed.currency)
        assertEquals("FERRERES Y SOLE", parsed.agentName)
        assertEquals("915436759", parsed.agentPhone)
        assertEquals("ferreres_b@e2000.es", parsed.email)
        assertEquals("600 000", parsed.insuredSum)
        assertTrue(parsed.subject.first { it.key == "address" }.value.contains("FERNANDO EL SANTO"))
    }

    @Test
    fun parses_modern_gnp_auto_policy_with_table_columns() {
        val text = """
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
            Prima Neta ${'$'}5,301.41
            Prima Neta con Descuento ${'$'}4,771.27
            Importe por Pagar ${'$'}6,829.35
            VEHÍCULO ASEGURADO
            Descripción FIESTA ST HB STD                    Categoría SUBCOMPACTO
            Serie 9BFBT10N168415958
            Modelo 2006              Placas PAT7002          Motor SIN NUMERO DE MOTOR
            Uso Particular           Procedencia VEHICULOS RESIDENTES
            DESGLOSE DE COBERTURAS Y SERVICIOS AMPARADOS POR LA PÓLIZA
            Descripción                              Suma Asegurada        Deducible
            DAÑOS MATERIALES PÉRDIDA TOTAL                 ${'$'}49,610          No aplica
            DAÑOS MATERIALES PÉRDIDA PARCIAL               ${'$'}49,610          ${'$'}1,488
            CRISTALES                                     AMPARADA           20%
            ROBO TOTAL                                      ${'$'}49,610          No aplica
            RESPONSABILIDAD CIVIL DAÑOS A TERCEROS       ${'$'}3,000,000          No aplica
            Total Coberturas y Servicios                  ${'$'}5,301.41
            Línea GNP 55-5227-9000
            gnp.com.mx
        """.trimIndent()

        val parsed = InsuranceParser.parse(text)

        assertEquals("auto", parsed.category)
        assertEquals("GNP", parsed.provider)
        assertEquals("Amplia", parsed.product)
        assertEquals("00000694468877", parsed.policyNumber)
        assertEquals("Laura Alicia Rojas Sanchez", parsed.holder)
        assertEquals("2025-10-09", parsed.validFrom)
        assertEquals("2026-10-09", parsed.validUntil)
        assertEquals("${'$'}6,829.35", parsed.premium)
        assertEquals("MXN", parsed.currency)
        assertEquals("", parsed.nextPaymentDate)
        assertEquals("gnp.com.mx", parsed.website)
        assertEquals("FIESTA ST HB STD 2006", parsed.subject.first { it.key == "vehicle" }.value)
        assertEquals("PAT7002", parsed.subject.first { it.key == "plate" }.value)
        assertEquals("9BFBT10N168415958", parsed.subject.first { it.key == "vin" }.value)
        assertTrue(parsed.coverages.any { it.name.contains("Danos materiales perdida total") && it.amount == "${'$'}49,610" })
    }

    @Test
    fun parses_thona_collective_accident_policy() {
        val text = """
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
        """.trimIndent()

        val parsed = InsuranceParser.parse(text)

        assertEquals("life", parsed.category)
        assertEquals("Thona Seguros", parsed.provider)
        assertEquals("TU ESTRELLA PROTEGIDO - B", parsed.product)
        assertEquals("17485-01", parsed.policyNumber)
        assertEquals("UNIVERSIDAD AUTÓNOMA CHAPINGO", parsed.holder)
        assertEquals("2018-01-01", parsed.validFrom)
        assertEquals("2018-12-31", parsed.validUntil)
        assertEquals("200,666.36", parsed.premium)
        assertEquals("MXN", parsed.currency)
    }

    @Test
    fun parses_axa_quote_without_inventing_policy_or_holder() {
        val text = """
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
        """.trimIndent()

        val parsed = InsuranceParser.parse(text)

        assertEquals("auto", parsed.category)
        assertEquals("AXA", parsed.provider)
        assertEquals("Amplia", parsed.product)
        assertEquals("", parsed.policyNumber)
        assertEquals("", parsed.holder)
        assertEquals("2021-10-01", parsed.validFrom)
        assertEquals("2022-10-01", parsed.validUntil)
        assertEquals("MARIA CRISTINA CARRERA ORTIZ", parsed.agentName)
        assertEquals("31,986.85", parsed.premium)
        assertEquals("MXN", parsed.currency)
        assertEquals("axa.mx", parsed.website)
        assertEquals("VOLKSWAGEN 8-150 WORKER TANDEM 2012", parsed.subject.first { it.key == "vehicle" }.value)
        assertEquals(
            "VALOR COMERCIAL AL 110 %",
            parsed.coverages.first { it.name == "Danos Materiales" }.amount,
        )
    }

    @Test
    fun does_not_invent_data_from_blank_seguros_mundial_form() {
        val text = """
            seguros mundial               tu compañía siempre               vida mundial
            SOLICITUD INDIVIDUAL PARA SEGURO VIDA GRUPO DEUDORES
            Nombre y Razón                                   Identificación                                   NIT
            II INFORMACIÓN PERSONAL DEL ASEGURADO
            Crédito No.            Valor Capital            Tipo de Documento                               Número Documento
            Primer Apellido        Segundo Apellido         Nombres                                          Peso   Estatura
            Sexo                   Fecha de Nacimiento      Edad     Ocupación Actual                        Estado Civil
            FIRMA DEL ASEGURADO                         CIUDAD Y FECHA                         HUELLA
        """.trimIndent()

        val parsed = InsuranceParser.parse(text)

        assertEquals("life", parsed.category)
        assertEquals("Seguros Mundial", parsed.provider)
        assertEquals("VIDA GRUPO DEUDORES", parsed.product)
        assertEquals("", parsed.policyNumber)
        assertEquals("", parsed.holder)
        assertEquals("", parsed.validFrom)
        assertEquals("", parsed.premium)
        assertEquals("", parsed.emergencyPhone)
    }

    @Test
    fun parses_cropped_auto_policy_without_missing_header_data() {
        val text = """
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
        """.trimIndent()

        val parsed = InsuranceParser.parse(text)

        assertEquals("auto", parsed.category)
        assertEquals("", parsed.provider)
        assertEquals("", parsed.product)
        assertEquals("", parsed.policyNumber)
        assertEquals("DANIEL IBARRA LOPEZ", parsed.holder)
        assertEquals("DANIEL IBARRA LOPEZ", parsed.agentName)
        assertEquals("", parsed.validFrom)
        assertEquals("", parsed.validUntil)
        assertEquals("6,685.31", parsed.premium)
        assertEquals("MXN", parsed.currency)
        assertEquals("quarterly", parsed.paymentFrequency)
        assertEquals("3.00%", parsed.deductible)
        assertEquals("36,000.00", parsed.insuredSum)
        assertEquals("VOLKSWAGEN JETTA 4P 5 OCUP STD 1991", parsed.subject.first { it.key == "vehicle" }.value)
        assertEquals("PRIVADO", parsed.subject.first { it.key == "use" }.value)
        assertTrue(parsed.coverages.any { it.name == "Danos materiales" && it.amount == "36,000.00" })
    }

    @Test
    fun parses_home_policy_without_inventing_policy_number() {
        val text = """
            SEGURO DE HOGAR
            Datos del inmueble asegurado
            Dirección: AV. REFORMA 123, CDMX
            Tipo de inmueble: CASA HABITACION
            Contenido asegurado: $ 500,000
            Vigencia: 01/01/2026 al 01/01/2027
            En caso de siniestro llamar al (55) 1234 5678
        """.trimIndent()

        val parsed = InsuranceParser.parse(text, categoryHint = "home")

        assertEquals("home", parsed.category)
        assertEquals("", parsed.policyNumber)
        assertTrue(parsed.subject.first { it.key == "address" }.value.contains("REFORMA 123"))
        assertEquals("CASA HABITACION", parsed.subject.first { it.key == "property_type" }.value)
        assertEquals("2026-01-01", parsed.validFrom)
        assertEquals("2027-01-01", parsed.validUntil)
    }
}
