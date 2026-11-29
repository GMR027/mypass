package app.mypass

object MedicalParser {
    data class Parsed(
        val title: String = "",
        val holder: String = "",
        val birthDate: String = "",
        val bloodType: String = "",
        val allergies: List<String> = emptyList(),
        val conditions: List<String> = emptyList(),
        val insuranceProvider: String = "",
        val insurancePlan: String = "",
        val insurancePolicy: String = "",
        val insuranceMember: String = "",
        val insurancePhone: String = "",
        val doctorName: String = "",
        val doctorPhone: String = "",
        val doctorClinic: String = "",
        val expiresAt: String = "",
        val notes: String = "",
        val confidence: Float = 0f,
        val detectedFields: Int = 0,
    )

    fun parse(text: String): Parsed {
        val lines = DocumentFields.lines(text)

        var holder = DocumentFields.cleanExtracted(
            DocumentFields.findLabeledValue(
                lines,
                listOf("NOMBRE DEL ASEGURADO", "ASEGURADO TITULAR", "TITULAR", "PACIENTE", "NOMBRE DEL PACIENTE"),
            ),
        )
        if (!looksLikeName(holder)) {
            holder = ""
        }

        val birthDate = DocumentFields.findDateNearLabels(
            lines,
            listOf("FECHA DE NACIMIENTO", "F. NACIMIENTO", "NACIMIENTO"),
        ).start

        val bloodType = parseBloodType(
            DocumentFields.findLabeledValue(
                lines,
                listOf("TIPO DE SANGRE", "GRUPO SANGUINEO", "GRUPO SANGÜÍNEO", "RH", "SANGRE"),
            ),
        )

        val allergies = parseList(lines, listOf("ALERGIAS", "ALERGIA"))
        val conditions = parseList(
            lines,
            listOf("DIAGNOSTICOS", "DIAGNOSTICO", "PADECIMIENTOS", "CONDICIONES", "ENFERMEDADES"),
        )

        val providerLabel = DocumentFields.cleanExtracted(
            DocumentFields.findLabeledValue(lines, listOf("ASEGURADORA", "SEGURO MEDICO", "COMPANIA ASEGURADORA")),
        )
        val provider = DocumentFields.matchProvider(text)
            .ifEmpty { DocumentFields.matchProvider(providerLabel) }
            .ifEmpty { DocumentFields.clean(providerLabel) }
        val plan = DocumentFields.cleanExtracted(
            DocumentFields.findLabeledValue(lines, listOf("PLAN DE SALUD", "PLAN", "COBERTURA")),
        ).take(120)
        val policyNumber = findValidated(
            lines,
            listOf("NO. POLIZA", "NUMERO DE POLIZA", "POLIZA"),
            ::looksLikePolicyNumber,
        )
        val memberId = findValidated(
            lines,
            listOf("NUMERO DE AFILIADO", "NO. AFILIADO", "AFILIADO", "CERTIFICADO", "NUMERO DE EMPLEADO"),
            ::looksLikePolicyNumber,
        )

        val insurancePhone = DocumentFields.findPhoneNearLabels(
            lines,
            listOf("SINIESTRO", "EMERGENCIA", "ASISTENCIA", "LLAMAR AL", "TELEFONO DE LA ASEGURADORA"),
            prefer800 = true,
        ).ifEmpty {
            lines.asSequence().map { DocumentFields.parsePhone(it) }.firstOrNull { it.isNotEmpty() }.orEmpty()
        }

        val doctorName = findValidated(
            lines,
            listOf("MEDICO TRATANTE", "NOMBRE DEL MEDICO", "MEDICO DE CABECERA", "DOCTOR"),
            ::looksLikeName,
        ).ifEmpty {
            findValidated(lines, listOf("MEDICO"), ::looksLikeName, allowNextLine = false)
        }
        val doctorPhone = DocumentFields.findPhoneNearLabels(
            lines,
            listOf("TELEFONO DEL MEDICO", "TEL. MEDICO", "TEL MEDICO", "CONSULTORIO"),
        )
        val doctorClinic = DocumentFields.cleanExtracted(
            DocumentFields.findLabeledValue(lines, listOf("CLINICA U HOSPITAL", "HOSPITAL", "CLINICA", "CENTRO MEDICO")),
        )

        val expiryRange = DocumentFields.findDateNearLabels(
            lines,
            listOf("VALIDO HASTA", "FECHA DE VENCIMIENTO", "VENCIMIENTO", "VIGENCIA"),
        )
        val expiresAt = expiryRange.end.ifEmpty { expiryRange.start }

        val notes = findSectionText(lines, listOf("OBSERVACIONES", "NOTAS"), 4)

        val cleanDoctorName = if (looksLikeName(doctorName)) {
            DocumentFields.cleanExtracted(doctorName).replace(Regex("^(DR|DRA)\\.?\\s+", RegexOption.IGNORE_CASE), "")
        } else {
            ""
        }
        val fields = listOf(
            holder, birthDate, bloodType, allergies.joinToString(" "), conditions.joinToString(" "),
            provider, plan, policyNumber, memberId, insurancePhone, cleanDoctorName,
            doctorPhone, DocumentFields.clean(doctorClinic), expiresAt,
        )

        return Parsed(
            title = if (provider.isNotBlank()) "Carnet médico · $provider" else "",
            holder = holder,
            birthDate = birthDate,
            bloodType = bloodType,
            allergies = allergies,
            conditions = conditions,
            insuranceProvider = provider,
            insurancePlan = plan,
            insurancePolicy = policyNumber,
            insuranceMember = memberId,
            insurancePhone = insurancePhone,
            doctorName = cleanDoctorName,
            doctorPhone = doctorPhone,
            doctorClinic = DocumentFields.clean(doctorClinic),
            expiresAt = expiresAt,
            notes = notes,
            confidence = DocumentFields.confidenceFor(fields),
            detectedFields = fields.count { it.isNotBlank() },
        )
    }

    private fun looksLikeName(value: String): Boolean {
        val text = DocumentFields.clean(value)
        if (text.length !in 4..90 || Regex("\\d").containsMatchIn(text)) {
            return false
        }
        return Regex("[A-ZÁÉÍÓÚÜÑ]", RegexOption.IGNORE_CASE).containsMatchIn(text) &&
            !Regex("^(NOMBRE|DOMICILIO|DIRECCION|TITULAR|ASEGURADO|PACIENTE|RFC|CURP|TEL|TELEFONO)$")
                .matches(DocumentFields.normalizeLine(text))
    }

    private fun looksLikePolicyNumber(value: String): Boolean {
        val clean = DocumentFields.clean(value).replace(Regex("\\s+"), "")
        return clean.length in 5..32 &&
            Regex("\\d").containsMatchIn(clean) &&
            Regex("^[A-Z0-9][A-Z0-9./-]*$", RegexOption.IGNORE_CASE).matches(clean)
    }

    private fun findValidated(
        lines: List<String>,
        labels: List<String>,
        validator: (String) -> Boolean,
        allowNextLine: Boolean = true,
    ): String {
        val normalizedLabels = labels.map { DocumentFields.normalizeLine(it) }.filter { it.isNotEmpty() }
        for (start in lines.indices) {
            val normalized = DocumentFields.normalizeLine(lines[start])
            if (normalizedLabels.none { normalized.contains(it) }) {
                continue
            }
            val candidate = DocumentFields.cleanExtracted(
                DocumentFields.findLabeledValue(
                    lines.drop(start).take(3),
                    labels,
                    allowNextLine = allowNextLine,
                ),
            )
            if (candidate.isNotEmpty() && validator(candidate)) {
                return DocumentFields.clean(candidate)
            }
        }
        return ""
    }

    private fun parseList(lines: List<String>, labels: List<String>, maxLines: Int = 1): List<String> {
        val normalizedLabels = labels.map { DocumentFields.normalizeLine(it) }.filter { it.isNotEmpty() }
        for (index in lines.indices) {
            val normalized = DocumentFields.normalizeLine(lines[index])
            if (normalizedLabels.none { normalized.contains(it) }) {
                continue
            }
            val values = mutableListOf<String>()
            val direct = DocumentFields.findLabeledValue(
                listOf(lines[index]),
                labels,
                allowNextLine = false,
            )
            if (direct.isNotEmpty()) {
                values.addAll(direct.split(Regex("[,;|]")))
            }
            var next = index + 1
            var used = 0
            while (next < lines.size && used < maxLines) {
                val candidate = lines[next].trim()
                next += 1
                used += 1
                if (
                    candidate.isEmpty() ||
                    candidate.endsWith(":") ||
                    Regex("^(ALERGIAS|DIAGNOSTICOS|DIAGNOSTICO|PADECIMIENTOS|CONDICIONES|ASEGURADORA|SEGURO|PLAN|POLIZA|AFILIADO|CERTIFICADO|TELEFONO|MEDICO|CLINICA|HOSPITAL|VIGENCIA|OBSERVACIONES|NOTAS)")
                        .containsMatchIn(DocumentFields.normalizeLine(candidate))
                ) {
                    break
                }
                values.addAll(candidate.split(Regex("[,;|]")))
            }
            val cleaned = values
                .map { DocumentFields.cleanExtracted(it) }
                .filter {
                    it.length in 2..80 &&
                        !Regex("^NINGUNA?$|^NO APLICA$|^N/A$", RegexOption.IGNORE_CASE).matches(it)
                }
                .distinct()
                .take(8)
            if (cleaned.isNotEmpty()) {
                return cleaned
            }
        }
        return emptyList()
    }

    private fun parseBloodType(value: String): String {
        val normalized = DocumentFields.normalize(value).replace(Regex("\\s+"), " ")
        val match = Regex("\\b(AB|A|B|O)\\s*(POSITIVO|NEGATIVO|\\+|-)\\b").find(normalized) ?: return ""
        val group = match.groupValues[1]
        val rh = if (match.groupValues[2] == "POSITIVO" || match.groupValues[2] == "+") "+" else "-"
        return "$group$rh"
    }

    private fun findSectionText(lines: List<String>, labels: List<String>, maxLines: Int): String {
        val normalizedLabels = labels.map { DocumentFields.normalizeLine(it) }.filter { it.isNotEmpty() }
        for (index in lines.indices) {
            val normalized = DocumentFields.normalizeLine(lines[index])
            if (normalizedLabels.none { normalized.contains(it) }) {
                continue
            }
            val collected = mutableListOf<String>()
            val direct = DocumentFields.findLabeledValue(listOf(lines[index]), labels, allowNextLine = false)
            if (direct.isNotEmpty()) {
                collected.add(direct)
            }
            var next = index + 1
            while (next < lines.size && collected.size < maxLines) {
                val candidate = lines[next].trim()
                next += 1
                if (
                    candidate.isEmpty() ||
                    candidate.endsWith(":") ||
                    Regex("^(NOTAS|OBSERVACIONES|SEGURO|MEDICO|CONTACTO|VIGENCIA)")
                        .containsMatchIn(DocumentFields.normalizeLine(candidate))
                ) {
                    break
                }
                collected.add(candidate)
            }
            if (collected.isNotEmpty()) {
                return DocumentFields.clean(collected.joinToString(" ")).take(1000)
            }
        }
        return ""
    }
}
