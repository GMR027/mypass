package app.mypass

import org.junit.Assert.assertEquals
import org.junit.Test

class MedicalParserTest {
    @Test
    fun parses_a_medical_insurance_card() {
        val text = """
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
        """.trimIndent()

        val parsed = MedicalParser.parse(text)

        assertEquals("EDGAR GUZMAN", parsed.holder)
        assertEquals("1985-05-15", parsed.birthDate)
        assertEquals("O+", parsed.bloodType)
        assertEquals(listOf("penicilina", "látex"), parsed.allergies)
        assertEquals(listOf("asma", "diabetes"), parsed.conditions)
        assertEquals("GNP", parsed.insuranceProvider)
        assertEquals("Flex Plus", parsed.insurancePlan)
        assertEquals("91260FH12", parsed.insurancePolicy)
        assertEquals("000123456", parsed.insuranceMember)
        assertEquals("800 900 1292", parsed.insurancePhone)
        assertEquals("JUAN PEREZ", parsed.doctorName)
        assertEquals("55 1234 5678", parsed.doctorPhone)
        assertEquals("Hospital Ángeles", parsed.doctorClinic)
        assertEquals("2026-12-31", parsed.expiresAt)
        assertEquals(true, parsed.notes.contains("pulsera"))
    }

    @Test
    fun normalizes_negative_blood_types_and_does_not_mix_sections() {
        val text = """
            CARNET DE SALUD
            PACIENTE: ANA RUIZ
            GRUPO SANGUINEO: AB NEGATIVO
            ALERGIAS: NINGUNA
            PADECIMIENTOS: HIPERTENSION
            ASEGURADORA: MAPFRE
        """.trimIndent()

        val parsed = MedicalParser.parse(text)

        assertEquals("ANA RUIZ", parsed.holder)
        assertEquals("AB-", parsed.bloodType)
        assertEquals(emptyList<String>(), parsed.allergies)
        assertEquals(listOf("HIPERTENSION"), parsed.conditions)
        assertEquals("MAPFRE", parsed.insuranceProvider)
    }
}
