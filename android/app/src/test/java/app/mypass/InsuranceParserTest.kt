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
