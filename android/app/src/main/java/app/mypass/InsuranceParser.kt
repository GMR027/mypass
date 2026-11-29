package app.mypass

import java.time.LocalDate

object InsuranceParser {
    data class Subject(val key: String, val value: String)

    data class Coverage(val name: String, val amount: String = "", val notes: String = "")

    data class Parsed(
        val category: String = "other",
        val title: String = "",
        val provider: String = "",
        val product: String = "",
        val policyNumber: String = "",
        val memberId: String = "",
        val holder: String = "",
        val validFrom: String = "",
        val validUntil: String = "",
        val status: String = "active",
        val emergencyPhone: String = "",
        val assistancePhone: String = "",
        val agentName: String = "",
        val agentPhone: String = "",
        val email: String = "",
        val website: String = "",
        val premium: String = "",
        val currency: String = "MXN",
        val paymentFrequency: String = "",
        val nextPaymentDate: String = "",
        val insuredSum: String = "",
        val deductible: String = "",
        val subject: List<Subject> = emptyList(),
        val coverages: List<Coverage> = emptyList(),
        val notes: String = "",
        val confidence: Float = 0f,
        val detectedFields: Int = 0,
    )

    private val categoryKeywords = mapOf(
        "auto" to listOf(
            "SEGURO DE AUTOMOVILES", "SEGURO DE AUTO", "AUTOMOVIL", "VEHICULO ASEGURADO",
            "DATOS DEL VEHICULO", "PLACAS", "NUMERO DE SERIE", "VIN", "RESPONSABILIDAD CIVIL",
        ),
        "motorcycle" to listOf("MOTOCICLETA", "MOTO", "CILINDRAJE", "MOTOCICLISMO"),
        "home" to listOf(
            "SEGURO DE HOGAR", "SEGURO DE CASA", "HOGAR", "INMUEBLE ASEGURADO",
            "UBICACION DEL RIESGO", "CONTENIDOS", "TIPO DE INMUEBLE",
        ),
        "life" to listOf(
            "SEGURO DE VIDA", "VIDA INDIVIDUAL", "FALLECIMIENTO", "BENEFICIARIOS",
            "DESIGNACION DE LOS BENEFICIARIOS", "SUMA ASEGURADA",
        ),
        "travel" to listOf("SEGURO DE VIAJE", "VIAJE", "TURISTA", "DESTINO", "EQUIPAJE", "PASAJEROS"),
        "pet" to listOf("MASCOTA", "PERRO", "GATO", "MICROCHIP", "RAZA", "ESPECIE"),
        "business" to listOf(
            "SEGURO DE NEGOCIO", "EMPRESA", "RAZON SOCIAL", "GIRO", "COMERCIO",
            "RESPONSABILIDAD CIVIL EMPRESARIAL",
        ),
        "major_medical" to listOf(
            "GASTOS MEDICOS MAYORES", "GMM", "DEDUCIBLE", "COASEGURO", "RED HOSPITALARIA",
            "GAMA HOSPITALARIA", "BENEFICIO MAXIMO",
        ),
        "health" to listOf("SEGURO DE SALUD", "SALUD", "HOSPITAL", "CONSULTA", "ENFERMEDAD"),
    )

    private val categoryOrder = listOf(
        "auto", "motorcycle", "home", "life", "travel", "pet", "business", "major_medical", "health",
    )

    private val coverageNames = listOf(
        "DANOS MATERIALES", "ROBO TOTAL", "ROBO PARCIAL", "RESPONSABILIDAD CIVIL",
        "LUC", "GASTOS MEDICOS", "HONORARIOS MEDICOS", "HOSPITALIZACION", "CIRUGIA",
        "MATERNIDAD", "PROTECCION DENTAL", "EMERGENCIAS EN EL EXTRANJERO",
        "ASISTENCIA VIAL", "ASISTENCIA LEGAL", "GRUA", "CRISTALES", "INCENDIO",
        "INUNDACION", "TERREMOTO", "FALLECIMIENTO", "INVALIDEZ", "MUERTE ACCIDENTAL",
        "CONSULTA EXTERNA", "MEDICAMENTOS", "BENEFICIO MAXIMO",
    )

    private val subjectLabels = mapOf(
        "vehicle" to listOf("DESCRIPCION DEL VEHICULO", "DESCRIPCION"),
        "plate" to listOf("PLACAS", "PLACA", "MATRICULA"),
        "vin" to listOf("SERIE", "VIN", "NUMERO DE SERIE", "NO. DE SERIE", "NUMERO DE IDENTIFICACION VEHICULAR"),
        "engine" to listOf("MOTOR", "NUMERO DE MOTOR", "NO. DE MOTOR"),
        "color" to listOf("COLOR"),
        "use" to listOf("USO DEL VEHICULO", "USO"),
        "address" to listOf("DIRECCION", "DOMICILIO", "UBICACION DEL RIESGO", "INMUEBLE ASEGURADO"),
        "property_type" to listOf("TIPO DE INMUEBLE", "TIPO DE CONSTRUCCION", "USO DEL INMUEBLE"),
        "contents" to listOf("CONTENIDO ASEGURADO", "CONTENIDOS"),
        "mortgage" to listOf("HIPOTECA", "ACREEDOR"),
        "beneficiaries" to listOf("BENEFICIARIOS", "DESIGNACION DE LOS BENEFICIARIOS", "BENEFICIARIO"),
        "destination" to listOf("DESTINO DEL VIAJE", "DESTINO"),
        "travel_dates" to listOf("FECHAS DEL VIAJE", "PERIODO DE VIAJE"),
        "passengers" to listOf("PASAJEROS", "NO. DE PASAJEROS", "ASEGURADOS"),
        "pet" to listOf("NOMBRE DE LA MASCOTA", "MASCOTA", "ANIMAL"),
        "species" to listOf("ESPECIE"),
        "breed" to listOf("RAZA"),
        "microchip" to listOf("MICROCHIP", "CHIP"),
        "business" to listOf("NEGOCIO", "RAZON SOCIAL", "EMPRESA", "NOMBRE COMERCIAL"),
        "activity" to listOf("GIRO", "ACTIVIDAD ECONOMICA", "ACTIVIDAD"),
        "plan" to listOf("PLAN DE SEGURO", "TIPO DE PLAN", "PLAN CONTRATADO", "PLAN"),
        "network" to listOf("RED HOSPITALARIA", "TIPO DE RED", "GAMA HOSPITALARIA", "HOSPITALES"),
        "dependents" to listOf("DEPENDIENTES", "BENEFICIARIOS"),
        "deductible" to listOf("DEDUCIBLE"),
        "coinsurance" to listOf("COASEGURO"),
        "coinsurance_cap" to listOf("TOPE DE COASEGURO"),
        "sum" to listOf("SUMA ASEGURADA", "BENEFICIO MAXIMO", "SUMA ASEGURADA TOTAL"),
    )

    fun parse(text: String, categoryHint: String = "auto"): Parsed {
        val lines = DocumentFields.lines(text)
        val category = detectCategory(text, categoryHint)

        val providerLabel = DocumentFields.cleanExtracted(
            DocumentFields.findLabeledValue(
                lines,
                listOf("ASEGURADORA", "COMPANIA ASEGURADORA", "INSTITUCION DE SEGUROS"),
            ),
        )
        val provider = DocumentFields.matchProvider(text)
            .ifEmpty { DocumentFields.matchProvider(providerLabel) }
            .ifEmpty { DocumentFields.clean(providerLabel) }

        val product = DocumentFields.cleanExtracted(
            DocumentFields.findLabeledValue(
                lines,
                listOf("PLAN DE SEGURO", "TIPO DE PLAN", "PLAN CONTRATADO", "PRODUCTO", "PAQUETE", "COBERTURA", "PLAN"),
            ),
        ).take(120)

        val policyNumber = findPolicyNumber(lines)
        val memberId = findMemberNumber(lines, policyNumber)

        var holder = DocumentFields.cleanExtracted(
            DocumentFields.findLabeledValue(
                lines,
                listOf("NOMBRE DEL ASEGURADO", "ASEGURADO TITULAR", "ASEGURADO", "TITULAR", "PACIENTE"),
            ),
        )
        if (!looksLikeName(holder)) {
            holder = DocumentFields.cleanExtracted(DocumentFields.findLabeledValue(lines, listOf("CONTRATANTE")))
        }
        if (!looksLikeName(holder)) {
            holder = ""
        }

        val fromRange = DocumentFields.findDateNearLabels(
            lines,
            listOf(
                "VIGENCIA DESDE", "DESDE LAS 12", "FECHA DE INICIO DE VIGENCIA",
                "INICIO DE VIGENCIA", "VIGENCIA DE", "DESDE",
            ),
        )
        val untilRange = DocumentFields.findDateNearLabels(
            lines,
            listOf(
                "VIGENCIA HASTA", "HASTA LAS 12", "FECHA DE FIN DE VIGENCIA",
                "FIN DE VIGENCIA", "VENCIMIENTO", "HASTA",
            ),
        )
        var validFrom = fromRange.start
        var validUntil = untilRange.start
        if (validFrom.isEmpty() || validUntil.isEmpty()) {
            val general = DocumentFields.findDateNearLabels(lines, listOf("VIGENCIA"))
            if (validFrom.isEmpty()) {
                validFrom = general.start
            }
            if (validUntil.isEmpty()) {
                validUntil = general.end
            }
        }

        val nextPaymentDate = DocumentFields.findDateNearLabels(
            lines,
            listOf("PROXIMO PAGO", "SIGUIENTE PAGO", "FECHA DE PAGO", "PROXIMO VENCIMIENTO", "RENOVACION"),
        ).start

        val normalizedText = DocumentFields.normalize(text)
        val status = when {
            Regex("\\bCANCELADA\\b").containsMatchIn(normalizedText) -> "cancelled"
            Regex("\\bVENCIDA\\b|\\bPOLIZA VENCIDA\\b").containsMatchIn(normalizedText) -> "expired"
            Regex("\\bPOR RENOVAR\\b|\\bRENOVACION PENDIENTE\\b").containsMatchIn(normalizedText) -> "pending"
            else -> "active"
        }

        val emergencyPhone = findEmergencyPhone(lines)
        val assistancePhone = DocumentFields.findPhoneNearLabels(
            lines,
            listOf("ASISTENCIA VIAL", "ASISTENCIA 24", "ASISTENCIA", "GRUA", "AUXILIO VIAL"),
            prefer800 = true,
        )
        val agentPhone = DocumentFields.findPhoneNearLabels(
            lines,
            listOf("AGENTE", "ASESOR", "PROMOTOR", "AJUSTADOR"),
        )
        val agentName = findAgentName(lines)

        val email = DocumentFields.parseEmail(text)
        val website = DocumentFields.parseWebsite(text)

        val premium = findAmountByPriority(
            lines,
            listOf("PRIMA TOTAL", "TOTAL A PAGAR", "PRIMA ANUAL", "PRIMA NETA", "PRIMA"),
        )
        val insuredSum = DocumentFields.findAmountNearLabels(
            lines,
            listOf("SUMA ASEGURADA", "BENEFICIO MAXIMO", "LIMITE MAXIMO DE RESPONSABILIDAD", "SUMA ASEGURADA TOTAL"),
        )
        val deductibleAmount = DocumentFields.findAmountNearLabels(lines, listOf("DEDUCIBLE"))
        val coinsurance = findPercentage(lines, listOf("COASEGURO"))
        val coinsuranceCap = DocumentFields.findAmountNearLabels(lines, listOf("TOPE DE COASEGURO"))
        val deductible = listOf(
            deductibleAmount,
            if (coinsurance.isNotEmpty()) "Coaseguro $coinsurance" else "",
            if (coinsuranceCap.isNotEmpty()) "Tope $coinsuranceCap" else "",
        ).filter { it.isNotBlank() }.joinToString(" · ").take(120)

        val frequencyValue = DocumentFields.findLabeledValue(
            lines,
            listOf("FRECUENCIA DE PAGO", "FORMA DE PAGO", "PERIODICIDAD"),
        )
        val paymentFrequency = DocumentFields.paymentFrequencyFrom(frequencyValue)
            .ifEmpty { DocumentFields.paymentFrequencyFrom(text) }
        val currency = DocumentFields.currencyFrom(premium)
            .ifEmpty { DocumentFields.currencyFrom(insuredSum) }
            .ifEmpty { DocumentFields.currencyFrom(text) }
            .ifEmpty { "MXN" }

        val subject = buildSubjectList(category, lines, insuredSum, product)
        val coverages = extractCoverages(lines.take(160))
        val notes = extractSection(
            lines,
            listOf("EN CASO DE SINIESTRO", "COMO REPORTAR", "QUE HACER EN CASO", "INSTRUCCIONES EN CASO"),
            6,
        )

        val confidenceFields = listOf(
            provider, product, policyNumber, memberId, holder, validFrom, validUntil,
            emergencyPhone, assistancePhone, agentName, agentPhone, email, website, premium,
            paymentFrequency, nextPaymentDate, insuredSum, deductible,
        )
        val detectedFields = confidenceFields.count { it.isNotBlank() } + subject.size + coverages.size
        val title = when {
            provider.isNotBlank() && product.isNotBlank() -> "$provider · $product"
            provider.isNotBlank() -> provider
            else -> product
        }

        return Parsed(
            category = category,
            title = title,
            provider = provider,
            product = product,
            policyNumber = policyNumber,
            memberId = memberId,
            holder = holder,
            validFrom = validFrom,
            validUntil = validUntil,
            status = status,
            emergencyPhone = emergencyPhone,
            assistancePhone = assistancePhone,
            agentName = agentName,
            agentPhone = agentPhone,
            email = email,
            website = website,
            premium = premium,
            currency = currency,
            paymentFrequency = paymentFrequency,
            nextPaymentDate = nextPaymentDate,
            insuredSum = insuredSum,
            deductible = deductible,
            subject = subject,
            coverages = coverages,
            notes = notes,
            confidence = DocumentFields.confidenceFor(confidenceFields),
            detectedFields = detectedFields,
        )
    }

    fun detectCategory(text: String, fallback: String = "auto"): String {
        val normalized = DocumentFields.normalize(text)
        val scores = categoryKeywords.mapValues { (_, keywords) ->
            keywords.sumOf { keyword ->
                if (normalized.contains(keyword)) {
                    if (keyword.contains(' ')) 3 else 1
                } else {
                    0
                }
            }
        }
        var best = fallback
        var bestScore = scores[fallback] ?: 0
        for (category in categoryOrder) {
            if (category == fallback) {
                continue
            }
            val score = scores[category] ?: 0
            if (score > bestScore) {
                best = category
                bestScore = score
            }
        }
        return best
    }

    private fun looksLikePolicyNumber(value: String): Boolean {
        val clean = DocumentFields.clean(value).replace(Regex("\\s+"), "")
        if (clean.length !in 5..32) {
            return false
        }
        if (!Regex("\\d").containsMatchIn(clean) || !Regex("^[A-Z0-9][A-Z0-9./-]*$", RegexOption.IGNORE_CASE).matches(clean)) {
            return false
        }
        return !Regex("^\\d{1,2}[/.-]\\d{1,2}[/.-]\\d{2,4}$").matches(clean)
    }

    private fun findValidatedValue(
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

    private fun looksLikeName(value: String): Boolean {
        val text = DocumentFields.clean(value)
        if (text.length !in 4..90 || Regex("\\d").containsMatchIn(text)) {
            return false
        }
        if (Regex("^(NOMBRE|DOMICILIO|DIRECCION|TITULAR|ASEGURADO|CONTRATANTE|RFC|CURP|TEL|TELEFONO)$")
                .matches(DocumentFields.normalizeLine(text))
        ) {
            return false
        }
        return Regex("[A-ZÁÉÍÓÚÜÑ]", RegexOption.IGNORE_CASE).containsMatchIn(text)
    }

    private fun looksLikePlate(value: String): Boolean {
        val clean = DocumentFields.clean(value).replace(Regex("\\s+"), "")
        return Regex("^[A-Z0-9-]{5,12}$", RegexOption.IGNORE_CASE).matches(clean) &&
            Regex("\\d").containsMatchIn(clean) &&
            Regex("[A-Z]", RegexOption.IGNORE_CASE).containsMatchIn(clean)
    }

    private fun looksLikeVin(value: String): Boolean {
        val clean = DocumentFields.clean(value).replace(Regex("\\s+"), "")
        return Regex("^[A-HJ-NPR-Z0-9]{11,20}$", RegexOption.IGNORE_CASE).matches(clean)
    }

    private fun looksLikeEngine(value: String): Boolean {
        val clean = DocumentFields.clean(value).replace(Regex("\\s+"), "")
        return Regex("^[A-Z0-9-]{5,20}$", RegexOption.IGNORE_CASE).matches(clean) &&
            Regex("\\d").containsMatchIn(clean)
    }

    private fun looksLikeShortField(value: String): Boolean {
        val normalized = DocumentFields.normalizeLine(value)
        return normalized.length in 3..40 &&
            !Regex("[,;]").containsMatchIn(value) &&
            !Regex("^(CLAVE|TIPO|USO|MARCA|MODELO|CATEGORIA|SERIE|MOTOR|PLACAS|COLOR|DATOS|VEHICULO)$").matches(normalized)
    }

    private fun findPercentage(lines: List<String>, labels: List<String>): String {
        val normalizedLabels = labels.map { DocumentFields.normalizeLine(it) }.filter { it.isNotEmpty() }
        for (index in lines.indices) {
            val normalized = DocumentFields.normalizeLine(lines[index])
            if (normalizedLabels.none { normalized.contains(it) }) {
                continue
            }
            for (offset in 0..2) {
                val line = lines.getOrNull(index + offset) ?: continue
                Regex("(\\d{1,2}(?:[.,]\\d+)?)\\s*%").find(line)?.let { match ->
                    return "${match.groupValues[1].replace(',', '.')}%"
                }
            }
        }
        return ""
    }

    private fun findPolicyNumber(lines: List<String>): String {
        val direct = findValidatedValue(
            lines,
            listOf("NO. POLIZA", "NUMERO DE POLIZA", "POLIZA NUMERO", "POLIZA NO", "POLIZA:", "POLIZA"),
            ::looksLikePolicyNumber,
        )
        if (direct.isNotEmpty()) {
            return direct
        }
        for (line in lines) {
            val match = Regex("\\bPOLIZA\\s*[:#-]?\\s*([A-Z0-9][A-Z0-9./-]{4,30})\\b")
                .find(DocumentFields.normalizeLine(line))
            val candidate = match?.groupValues?.getOrNull(1).orEmpty()
            if (looksLikePolicyNumber(candidate)) {
                return DocumentFields.clean(candidate)
            }
        }
        return ""
    }

    private fun findMemberNumber(lines: List<String>, policyNumber: String): String {
        return findValidatedValue(
            lines,
            listOf(
                "NUMERO DE CERTIFICADO", "NO. CERTIFICADO", "CERTIFICADO",
                "NUMERO DE AFILIADO", "NO. AFILIADO", "AFILIADO",
                "NUMERO DE CONTRATO", "NO. CONTRATO", "CONTRATO", "MEMBER ID", "MIEMBRO",
            ),
            { candidate -> looksLikePolicyNumber(candidate) && candidate != policyNumber },
        )
    }

    private fun findAgentName(lines: List<String>): String {
        val value = findValidatedValue(
            lines,
            listOf("NOMBRE DEL AGENTE", "AGENTE", "ASESOR", "PROMOTOR"),
            { candidate -> looksLikeName(DocumentFields.clean(candidate).replace(Regex("^\\d{4,}\\s+"), "")) },
        )
        if (value.isEmpty()) {
            return ""
        }
        val cleaned = DocumentFields.clean(value).replace(Regex("^\\d{4,}\\s+"), "")
        return if (looksLikeName(cleaned)) cleaned else ""
    }

    private fun findAmountByPriority(lines: List<String>, labels: List<String>): String {
        for (label in labels) {
            val value = DocumentFields.findAmountNearLabels(lines, listOf(label))
            if (value.isNotEmpty()) {
                return value
            }
        }
        return ""
    }

    private fun findEmergencyPhone(lines: List<String>): String {
        val labeled = DocumentFields.findPhoneNearLabels(
            lines,
            listOf(
                "SINIESTRO", "EMERGENCIA", "ASISTENCIA", "24 HORAS", "24 HRS", "LLAMAR AL",
                "CENTRAL DE EMERGENCIA", "LINEA DE ATENCION",
            ),
            prefer800 = true,
        )
        if (labeled.isNotEmpty()) {
            return labeled
        }
        val phones = lines.flatMap { line ->
            Regex("(?:\\+?\\d[\\d\\s().-]{8,}\\d)").findAll(line).map { it.value }.toList()
        }.mapNotNull { DocumentFields.parsePhone(it).takeIf(String::isNotEmpty) }
        return phones.firstOrNull { DocumentFields.digitsOnly(it).startsWith("800") } ?: phones.firstOrNull().orEmpty()
    }

    private fun addSubject(subjects: MutableList<Subject>, key: String, value: String) {
        val clean = DocumentFields.cleanExtracted(value)
        if (
            clean.isBlank() ||
            subjects.any { it.key == key } ||
            Regex("^(CLAVE|TIPO|USO|MARCA|MODELO|CATEGORIA|SERIE|MOTOR|PLACAS|COLOR|DATOS|VEHICULO|NOMBRE)$")
                .matches(DocumentFields.normalizeLine(clean))
        ) {
            return
        }
        subjects.add(Subject(key, clean.take(240)))
    }

    private fun findVehicleDescription(lines: List<String>): String {
        val description = DocumentFields.cleanExtracted(
            DocumentFields.findLabeledValue(lines, subjectLabels["vehicle"].orEmpty()),
        )
        if (
            description.isNotEmpty() &&
            description.length <= 80 &&
            looksLikeShortField(description) &&
            !Regex("^(NOMBRE|DOMICILIO|TIPO|USO|CLAVE|CATEGORIA)").containsMatchIn(DocumentFields.normalizeLine(description))
        ) {
            return description
        }
        val parts = listOf("MARCA", "MODELO", "AÑO", "ANIO")
            .map { DocumentFields.cleanExtracted(DocumentFields.findLabeledValue(lines, listOf(it))) }
            .filter { it.isNotBlank() && looksLikeShortField(it) }
        val joined = parts.joinToString(" ")
        return if (joined.length <= 80) joined else ""
    }

    private fun extractSection(lines: List<String>, labels: List<String>, maxLines: Int): String {
        val normalizedLabels = labels.map { DocumentFields.normalizeLine(it) }.filter { it.isNotEmpty() }
        for (index in lines.indices) {
            val normalized = DocumentFields.normalizeLine(lines[index])
            if (normalizedLabels.none { normalized.contains(it) }) {
                continue
            }
            val collected = mutableListOf<String>()
            var next = index + 1
            while (next < lines.size && collected.size < maxLines) {
                val candidate = lines[next].trim()
                next += 1
                if (candidate.isEmpty()) {
                    continue
                }
                val candidateNormalized = DocumentFields.normalizeLine(candidate)
                if (
                    candidateNormalized.endsWith(":") ||
                    Regex("^(COBERTURAS|PRIMA|DEDUCIBLE|BENEFICIARIOS|CONDICIONES|EXCLUSIONES|DATOS|AVISO|TELEFONO)")
                        .containsMatchIn(candidateNormalized)
                ) {
                    break
                }
                if (Regex("^NOMBRE\\b.*(PARENTESCO|PARTICIPACION|%)").containsMatchIn(candidateNormalized)) {
                    continue
                }
                collected.add(candidate)
            }
            if (collected.isNotEmpty()) {
                return DocumentFields.clean(collected.joinToString("\n")).take(1200)
            }
        }
        return ""
    }

    private fun extractCoverages(lines: List<String>): List<Coverage> {
        val found = mutableListOf<Coverage>()
        for (raw in lines) {
            val normalized = DocumentFields.normalizeLine(raw)
            if (normalized.length > 130 || normalized.contains("GASTOS MEDICOS MAYORES")) {
                continue
            }
            if (Regex("^(CARATULA|POLIZA|SEGURO DE|DATOS DE|GASTOS MEDICOS MAYORES)").containsMatchIn(normalized) &&
                !Regex("\\d").containsMatchIn(normalized)
            ) {
                continue
            }
            for (name in coverageNames) {
                if (!normalized.contains(name) || found.any { it.name == displayCoverage(name) }) {
                    continue
                }
                val amount = Regex("\\$?\\s?\\d[\\d.,]*(?:\\s*(?:M\\.N\\.|MXN|USD|%)|)", RegexOption.IGNORE_CASE)
                    .find(raw)?.value?.let(DocumentFields::clean)?.take(80).orEmpty()
                val notes = when {
                    amount.isEmpty() && Regex("CUBIERTO", RegexOption.IGNORE_CASE).containsMatchIn(raw) -> "Cubierto"
                    amount.isEmpty() && Regex("NO APLICA|N/A", RegexOption.IGNORE_CASE).containsMatchIn(raw) -> "No aplica"
                    else -> ""
                }
                found.add(Coverage(displayCoverage(name), amount, notes))
                break
            }
            if (found.size >= 8) {
                break
            }
        }
        return found
    }

    private fun displayCoverage(name: String): String {
        return name.lowercase().replaceFirstChar { it.titlecase() }
    }

    private fun buildSubjectList(
        category: String,
        lines: List<String>,
        insuredSum: String,
        product: String,
    ): List<Subject> {
        val sourceLines = lines.take(160)
        val subjects = mutableListOf<Subject>()
        when (category) {
            "auto", "motorcycle" -> {
                addSubject(subjects, "vehicle", findVehicleDescription(sourceLines))
                addSubject(subjects, "plate", findValidatedValue(sourceLines, subjectLabels["plate"].orEmpty(), ::looksLikePlate))
                addSubject(subjects, "vin", findValidatedValue(sourceLines, subjectLabels["vin"].orEmpty(), ::looksLikeVin))
                addSubject(subjects, "engine", findValidatedValue(sourceLines, subjectLabels["engine"].orEmpty(), ::looksLikeEngine))
                addSubject(subjects, "color", findValidatedValue(sourceLines, subjectLabels["color"].orEmpty(), ::looksLikeShortField))
                addSubject(subjects, "use", findValidatedValue(sourceLines, subjectLabels["use"].orEmpty(), ::looksLikeShortField))
            }
            "home" -> {
                addSubject(subjects, "address", DocumentFields.findLabeledValue(sourceLines, subjectLabels["address"].orEmpty()))
                addSubject(subjects, "property_type", DocumentFields.findLabeledValue(sourceLines, subjectLabels["property_type"].orEmpty()))
                addSubject(subjects, "contents", DocumentFields.findLabeledValue(sourceLines, subjectLabels["contents"].orEmpty()))
                addSubject(subjects, "mortgage", DocumentFields.findLabeledValue(sourceLines, subjectLabels["mortgage"].orEmpty()))
            }
            "life" -> {
                addSubject(subjects, "beneficiaries", extractSection(sourceLines, subjectLabels["beneficiaries"].orEmpty(), 4))
                addSubject(subjects, "sum", insuredSum)
            }
            "travel" -> {
                addSubject(subjects, "destination", DocumentFields.findLabeledValue(sourceLines, subjectLabels["destination"].orEmpty()))
                addSubject(subjects, "travel_dates", DocumentFields.findLabeledValue(sourceLines, subjectLabels["travel_dates"].orEmpty()))
                addSubject(subjects, "passengers", DocumentFields.findLabeledValue(sourceLines, subjectLabels["passengers"].orEmpty()))
            }
            "pet" -> {
                addSubject(subjects, "pet", DocumentFields.findLabeledValue(sourceLines, subjectLabels["pet"].orEmpty()))
                addSubject(subjects, "species", DocumentFields.findLabeledValue(sourceLines, subjectLabels["species"].orEmpty()))
                addSubject(subjects, "breed", DocumentFields.findLabeledValue(sourceLines, subjectLabels["breed"].orEmpty()))
                addSubject(subjects, "microchip", DocumentFields.findLabeledValue(sourceLines, subjectLabels["microchip"].orEmpty()))
            }
            "business" -> {
                addSubject(subjects, "business", DocumentFields.findLabeledValue(sourceLines, subjectLabels["business"].orEmpty()))
                addSubject(subjects, "address", DocumentFields.findLabeledValue(sourceLines, subjectLabels["address"].orEmpty()))
                addSubject(subjects, "activity", DocumentFields.findLabeledValue(sourceLines, subjectLabels["activity"].orEmpty()))
            }
            "health", "major_medical" -> {
                addSubject(subjects, "plan", product)
                addSubject(subjects, "network", DocumentFields.findLabeledValue(sourceLines, subjectLabels["network"].orEmpty()))
                addSubject(subjects, "dependents", DocumentFields.findLabeledValue(sourceLines, subjectLabels["dependents"].orEmpty()))
                addSubject(subjects, "deductible", DocumentFields.findAmountNearLabels(sourceLines, subjectLabels["deductible"].orEmpty()))
                addSubject(subjects, "coinsurance", findPercentage(sourceLines, subjectLabels["coinsurance"].orEmpty()))
                addSubject(subjects, "coinsurance_cap", DocumentFields.findAmountNearLabels(sourceLines, subjectLabels["coinsurance_cap"].orEmpty()))
            }
            else -> addSubject(subjects, "sum", insuredSum)
        }
        return subjects
    }
}
