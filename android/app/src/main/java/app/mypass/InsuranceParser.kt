package app.mypass

import java.text.Normalizer
import java.util.Locale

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

    private data class MoneyToken(val index: Int, val value: String)

    private val categoryKeywords = mapOf(
        "auto" to listOf(
            "SEGURO DE AUTOMOVILES", "SEGURO DE AUTO", "AUTOMOVIL", "VEHICULO ASEGURADO",
            "DATOS DEL VEHICULO", "PLACAS", "NUMERO DE SERIE", "VIN", "RESPONSABILIDAD CIVIL",
        ),
        "motorcycle" to listOf(
            "MOTOCICLETA", "MOTO", "MOTOS", "MOTONETA", "CILINDRAJE", "MOTOCICLISMO", "TIPO: MOTOS",
        ),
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
        "address" to listOf("SITUACION DEL RIESGO", "DIRECCION", "DOMICILIO", "UBICACION DEL RIESGO", "INMUEBLE ASEGURADO"),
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

    private val motorcycleMarker = Regex("\\bTIPO\\s*:\\s*MOTOS?\\b|\\bMOTONETA\\b|\\bMOTOCICLETA\\b|\\bMOTOCICLISMO\\b")
    private val businessMarker = Regex(
        "\\bR\\.?C\\.?\\s+EMPRESAS\\b|\\bEMPRESAS Y AUTONOMOS\\b|\\bRESPONSABILIDAD CIVIL GENERAL\\b|\\bRESPONSABILIDAD CIVIL EMPRESAS\\b",
    )
    private val lifeMarker = Regex(
        "\\bSEGURO\\s+(?:DE\\s+)?ACCIDENTES PERSONALES\\b|\\bACCIDENTES PERSONALES COLECTIVO\\b|" +
            "\\bSEGURO VIDA GRUPO DEUDORES\\b|\\bSOLICITUD INDIVIDUAL PARA SEGURO VIDA\\b",
    )
    private val coverageStop = Regex(
        "^(?:DESGLOSE DE COBERTURAS|PRIMA NETA|OTROS DESCUENTOS|FINANCIAMIENTO|GASTOS DE EXPEDICION|" +
            "I\\.?V\\.?A\\.?|PRIMA TOTAL|TOTAL A PAGAR|TOTAL COBERTURAS|TOTAL POLIZA|IMPORTE POR PAGAR|" +
            "PAGINA|CARATULA|NOTAS|OBSERVACIONES|IMPORTANTE|ARTICULO|EN TESTIMONIO|CONTACTO|" +
            "REPORTE DE SINIESTROS?|N\\*$|HTTPS?://|LAS SUMAS ASEGURADAS|A\\.N\\.A\\.|SE INVITA|" +
            "CANAL DE VENTA|FIRMA DEL|ORIGINAL -|COMPROBANTE|FACTURA|AVISO DE COBRO|" +
            "COMPANIA MEXICANA DE SEGUROS|TODO SINIESTRO|ESTA POLIZA QUEDA|FOLIO:|GLOSARIO|" +
            "CONDUCTOR HABITUAL|BENEFICIARIO PREFERENTE|LINEA GNP)",
    )

    private fun keywordPresent(normalized: String, keyword: String): Boolean {
        val cleanKeyword = DocumentFields.normalizeLine(keyword)
        if (cleanKeyword.isEmpty()) {
            return false
        }
        if (cleanKeyword.contains(Regex("\\s"))) {
            return normalized.contains(cleanKeyword)
        }
        return Regex("(^|[^A-Z0-9])${Regex.escape(cleanKeyword)}(?![A-Z0-9])").containsMatchIn(normalized)
    }

    fun detectCategory(text: String, fallback: String = "auto"): String {
        val normalized = DocumentFields.normalize(text)
        val scores = categoryKeywords.mapValues { (_, keywords) ->
            keywords.sumOf { keyword ->
                if (keywordPresent(normalized, keyword)) {
                    if (keyword.contains(Regex("\\s"))) 3 else 1
                } else {
                    0
                }
            }
        }.toMutableMap()
        if (motorcycleMarker.containsMatchIn(normalized)) {
            scores["motorcycle"] = (scores["motorcycle"] ?: 0) + 10
        }
        if (businessMarker.containsMatchIn(normalized)) {
            scores["business"] = (scores["business"] ?: 0) + 8
        }
        if (lifeMarker.containsMatchIn(normalized)) {
            scores["life"] = (scores["life"] ?: 0) + 10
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
        for (start in lines.indices) {
            val raw = lines[start]
            if (labels.none { DocumentFields.hasLabel(raw, it) }) {
                continue
            }
            val normalizedRaw = DocumentFields.normalizeLine(raw)
            if (
                Regex("\\bCERTIFICADO\\s+(?:SAT|DEL EMISOR)\\b|\\bSERIE DE CERTIFICADO\\b")
                    .containsMatchIn(normalizedRaw)
            ) {
                continue
            }
            for (label in labels) {
                if (!DocumentFields.hasLabel(raw, label)) {
                    continue
                }
                val sameLine = DocumentFields.cleanExtracted(DocumentFields.valueAfterLabel(raw, label))
                if (sameLine.isNotEmpty() && validator(sameLine)) {
                    return DocumentFields.clean(sameLine)
                }
            }
            if (raw.count { it == ':' } > 1) {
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
        if (text.length !in 4..90) {
            return false
        }
        if (Regex("\\d").containsMatchIn(text)) {
            return false
        }
        if (Regex("[@/:|<>]").containsMatchIn(text)) {
            return false
        }
        if (Regex("\\.(?:com|mx|net|org|gob)\\b", RegexOption.IGNORE_CASE).containsMatchIn(text)) {
            return false
        }
        val normalized = DocumentFields.normalizeLine(text)
        if (Regex("^(?:EL MISMO|LA MISMA|EL MISMO ASEGURADO|MISMO|MISMA|NINGUNO|NINGUNA|NO APLICA|N/A)$").matches(normalized)) {
            return false
        }
        if (!Regex("^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ.'’ -]+$").matches(text)) {
            return false
        }
        if (!Regex("[A-Za-zÁÉÍÓÚÜÑáéíóúüñ]").containsMatchIn(text)) {
            return false
        }
        if (Regex("^(NOMBRE|DOMICILIO|DIRECCION|TITULAR|ASEGURADO|CONTRATANTE|RFC|CURP|TEL|TELEFONO)$").matches(normalized)) {
            return false
        }
        val compact = normalized.replace(Regex("[^A-Z0-9]"), "")
        if (
            Regex(
                "^(NOMBRE|NOMBRES|APELLIDO|APELLIDOS|PRIMERAPELLIDO|SEGUNDOAPELLIDO|DOMICILIO|DIRECCION|" +
                    "TITULAR|ASEGURADO|CONTRATANTE|RFC|CURP|TEL|TELEFONO|CORREO|EMAIL|FECHA|" +
                    "FECHANACIMIENTO|VIGENCIA|POLIZA|COTIZACION|PRESUPUESTO|CREDITO|VALOR|CAPITAL|" +
                    "DOCUMENTO|NUMERODOCUMENTO|TIPODEDOCUMENTO|TIPODEPERSONA|TIPO|PESO|ESTATURA|SEXO|" +
                    "EDAD|OCUPACION|ESTADOCIVIL|CIUDAD|ESTADO|POBLACION|GENERO|RESIDENCIA|" +
                    "DIRECCIONRESIDENCIA|AMPAROS|BENEFICIOS|PRIMA|DETALLE|DESCRIPCION|PETICION|" +
                    "VEHICULO|MODELO|MARCA|PLACAS|SERIE|MOTOR|CODIGO|CLIENTE|CIUDADYFECHA|" +
                    "FIRMADELASEGURADO)$",
            ).matches(compact)
        ) {
            return false
        }
        if (
            Regex(
                "\\b(ASEGURADORA|ASEGURADO|CONTRATANTE|POLIZA|SEGUROS?|COMPANIA|TELEFONO|DOMICILIO|" +
                    "DIRECCION|CORREO|AVISO|IMPORTANTE|FUNCIONARIO|ORIGINAL|CLIENTE|AGENTE|CUENTA|" +
                    "CONTRATO|COTIZACION|PRESUPUESTO|CORREDOR|CORREDURIA|DETALLE|DESCRIPCION|PRIMA|" +
                    "PETICION|VEHICULO|CARACTERISTICAS|CREDITO|VALOR|CAPITAL|DOCUMENTO|RESIDENCIA|" +
                    "APELLIDO|APELLIDOS|NOMBRES|PESO|ESTATURA|OCUPACION|AMPAROS|BENEFICIOS|SALDO|" +
                    "DEUDA|CIUDAD|FECHA|HUELLA|FIRMA|TIPO|ESTADO|POBLACION|GENERO|EDAD|SEXO)\\b",
            ).containsMatchIn(normalized)
        ) {
            return false
        }
        return true
    }

    private fun looksLikePlate(value: String): Boolean {
        val clean = DocumentFields.clean(value).replace(Regex("\\s+"), "").uppercase(Locale.US)
        if (!Regex("^[A-Z0-9-]{2,12}$").matches(clean) || !Regex("[A-Z]").containsMatchIn(clean)) {
            return false
        }
        if (Regex("^\\d+$").matches(clean)) {
            return false
        }
        if (!Regex("\\d").containsMatchIn(clean) && !Regex("^[A-Z]{2,4}$").matches(clean)) {
            return false
        }
        return !Regex("^(PRIVADO|PARTICULAR|PUBLICO|CARGA|MOTOS|MOTO|AUTO|CAMION|TRANSPORTE|NINGUNO|NINGUNA|NO|SI|N/A)$")
            .matches(clean)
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
            !Regex("[,;:]").containsMatchIn(value) &&
            !Regex("^(CLAVE|TIPO|USO|MARCA|MODELO|CATEGORIA|SERIE|MOTOR|PLACAS|COLOR|DATOS|VEHICULO)$").matches(normalized)
    }

    private fun looksLikeVehicleDescription(value: String): Boolean {
        val text = DocumentFields.clean(value)
        val normalized = DocumentFields.normalizeLine(text)
        if (text.length !in 3..130) {
            return false
        }
        if (!Regex("[A-Za-zÁÉÍÓÚÜÑ]", RegexOption.IGNORE_CASE).containsMatchIn(text)) {
            return false
        }
        return !Regex("^(DATOS|VEHICULO|DESCRIPCION|NOMBRE|DOMICILIO|ASEGURADO|POLIZA|SEGURO)$").matches(normalized)
    }

    private fun findPercentage(lines: List<String>, labels: List<String>): String {
        for (index in lines.indices) {
            val raw = lines[index]
            if (labels.none { DocumentFields.hasLabel(raw, it) }) {
                continue
            }
            for (offset in 0..2) {
                val line = lines.getOrNull(index + offset) ?: continue
                for (match in Regex("(?<!\\d)(\\d{1,3}(?:[.,]\\d+)?)\\s*%").findAll(line)) {
                    val value = match.groupValues[1].replace(',', '.').toDoubleOrNull() ?: continue
                    if (value > 0 && value <= 100) {
                        return "${match.groupValues[1].replace(',', '.')}%"
                    }
                }
            }
        }
        return ""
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

    private fun extractSection(lines: List<String>, labels: List<String>, maxLines: Int): String {
        for (index in lines.indices) {
            val raw = lines[index]
            val match = labels
                .mapNotNull { DocumentFields.findLabelMatch(raw, it) }
                .minByOrNull { it.start }
            if (match == null || match.start > 8) {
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

    private fun stripAccentsKeepCase(value: String): String {
        val decomposed = Normalizer.normalize(value, Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{Mn}+"), "")
    }

    private fun formatCoverageName(value: String): String {
        var name = DocumentFields.clean(value).replace(Regex("\\s+"), " ").trim()
        name = name.replace(Regex("\\s+[A-Z]\\)\\s*$", RegexOption.IGNORE_CASE), "")
            .replace(Regex("[\\s*.:;-]+$"), "")
            .replace(Regex("^[\\s*.:;-]+"), "")
        if (name.isEmpty()) {
            return ""
        }
        val letters = name.replace(Regex("[^A-Za-zÁÉÍÓÚÜÑáéíóúüñ]"), "")
        val isUpper = letters.isNotEmpty() && letters == letters.uppercase(Locale.US)
        val unaccented = stripAccentsKeepCase(name)
        if (!isUpper) {
            return unaccented
        }
        val lower = unaccented.lowercase(Locale("es", "MX"))
        return lower.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale("es", "MX")) else it.toString() }
    }

    private fun formatCoverageStatus(value: String): String {
        val normalized = DocumentFields.normalizeLine(value)
        return when {
            normalized.startsWith("AMPARAD") -> "Amparado"
            normalized.startsWith("CUBIERT") -> "Cubierto"
            normalized.startsWith("INCLUIDO") -> "Incluido"
            Regex("^NO APLICA|^N/A$").containsMatchIn(normalized) -> "No aplica"
            else -> DocumentFields.clean(value)
        }
    }

    private fun isCoverageHeader(line: String): Boolean {
        val normalized = DocumentFields.normalizeLine(line)
        if (!normalized.contains("COBERTURA") && !(normalized.contains("SUMA ASEGURADA") && normalized.contains("DEDUCIBLE"))) {
            return false
        }
        return normalized.contains("DEDUCIBLE") ||
            normalized.contains("PRIMA") ||
            normalized.contains("SUMA ASEGURADA") ||
            normalized.contains("LIMITE MAXIMO") ||
            normalized.contains("ASEGURADA")
    }

    private fun isTableHeader(line: String): Boolean {
        val normalized = DocumentFields.normalizeLine(line)
        if (Regex("\\d").containsMatchIn(normalized)) {
            return false
        }
        val words = listOf(
            "COBERTURAS", "LIMITE MAXIMO", "DEDUCIBLES", "PRIMA", "SUMA ASEGURADA",
            "BENEFICIO MAXIMO", "DEDUCIBLE", "COASEGURO",
        )
        return words.count { normalized.contains(it) } >= 2
    }

    private fun moneyTokens(raw: String): List<MoneyToken> {
        val tokens = mutableListOf<MoneyToken>()
        val regex = Regex(
            "(?:\\$\\s*\\d[\\d.,]*(?:\\s*(?:M\\.N\\.|MXN|USD|EUR|EUROS))?)|" +
                "(?:\\b\\d{1,3}(?:[.,\\s]\\d{3})+(?:[.,]\\d{1,2})?\\b)|(?:\\b\\d+\\.\\d{2}\\b)",
        )
        for (match in regex.findAll(raw)) {
            val after = raw.substring(match.range.last + 1)
            if (Regex("^\\s*%").containsMatchIn(after)) {
                continue
            }
            val value = DocumentFields.clean(match.value)
            if (value.isNotEmpty()) {
                tokens.add(MoneyToken(match.range.first, value))
            }
        }
        return tokens
    }

    private fun parseCoverageRow(raw: String, pendingName: String = ""): Coverage? {
        var source = raw.trim().replace(Regex("^\\d{1,3}[._-]?\\s+(?=[A-ZÁÉÍÓÚÑ])", RegexOption.IGNORE_CASE), "")
        if (pendingName.isNotBlank()) {
            source = "$pendingName $source"
        }
        if (source.isEmpty()) {
            return null
        }
        val money = moneyTokens(source)
        val statusRegex = Regex("(AMPARAD[OA]|CUBIERTO|CUBIERTA|INCLUIDO|NO APLICA|N/A)\\b", RegexOption.IGNORE_CASE)
        val statusMatch = statusRegex.find(source)
        val firstMoney = money.firstOrNull()
        val moneyIndex = firstMoney?.index ?: Int.MAX_VALUE
        val statusIndex = statusMatch?.range?.first ?: Int.MAX_VALUE
        val firstMarker = minOf(moneyIndex, statusIndex)
        if (firstMarker == Int.MAX_VALUE || firstMarker <= 0) {
            return null
        }

        var name = source.substring(0, firstMarker).replace(Regex("\\s+"), " ").trim()
        name = name.replace(Regex("\\s+[A-Z]\\)\\s*$", RegexOption.IGNORE_CASE), "")
            .replace(Regex("[\\s*.:;-]+$"), "")
            .replace(Regex("^[\\s*.:;-]+"), "")
            .replace(Regex("\\s+(?:CUBRE|PROVEE|ENDOSO ESPECIAL)\\b.*$", RegexOption.IGNORE_CASE), "")
            .trim()
            .replace(Regex("\\s+VALOR COMERCIAL\\b.*$", RegexOption.IGNORE_CASE), "")
            .trim()
        if (name.length !in 3..150) {
            return null
        }
        val nameNormalized = DocumentFields.normalizeLine(name)
        if (
            Regex("^(OPERA SUB|LAS SUMAS|NOTA|IMPORTANTE|ARTICULO|PRIMA|TOTAL|PAGINA|COBERTURAS)")
                .containsMatchIn(nameNormalized) ||
            !Regex("[A-ZÁÉÍÓÚÜÑ]", RegexOption.IGNORE_CASE).containsMatchIn(name)
        ) {
            return null
        }
        val formattedName = formatCoverageName(name)
        if (formattedName.isEmpty()) {
            return null
        }

        var amount = ""
        var notes = ""
        if (moneyIndex < statusIndex) {
            amount = firstMoney?.value.orEmpty().take(80)
        } else if (statusMatch != null) {
            notes = formatCoverageStatus(statusMatch.groupValues[1])
        }
        val commercialMatch = Regex(
            "\\bVALOR COMERCIAL(?:\\s+AL\\s+\\d+\\s*%)?",
            RegexOption.IGNORE_CASE,
        ).find(source.substring(0, firstMarker))
        if (commercialMatch != null) {
            amount = DocumentFields.clean(commercialMatch.value).take(80)
            if (moneyIndex < statusIndex && firstMoney != null) {
                notes = "Deducible ${firstMoney.value}".take(80)
            }
        }
        return Coverage(formattedName, amount, notes)
    }

    private fun extractCoverages(lines: List<String>): List<Coverage> {
        var headerIndex = -1
        for (index in 0 until minOf(lines.size, 220)) {
            if (isCoverageHeader(lines[index])) {
                headerIndex = index
                break
            }
        }

        val found = mutableListOf<Coverage>()
        val seen = mutableSetOf<String>()
        if (headerIndex >= 0) {
            var pending = ""
            val limit = minOf(lines.size, headerIndex + 60)
            var index = headerIndex + 1
            while (index < limit && found.size < 16) {
                val raw = lines[index]
                index += 1
                val normalized = DocumentFields.normalizeLine(raw)
                if (coverageStop.containsMatchIn(normalized)) {
                    break
                }
                if (raw.isBlank() || isTableHeader(raw) || normalized.startsWith("DESGLOSE DE COBERTURAS")) {
                    continue
                }
                if (Regex("^OPERA SUB|^LAS SUMAS ASEGURADAS").containsMatchIn(normalized)) {
                    pending = ""
                    continue
                }
                val hasMarker = moneyTokens(raw).isNotEmpty() ||
                    Regex("(AMPARAD[OA]|CUBIERTO|CUBIERTA|INCLUIDO|NO APLICA|N/A)\\b", RegexOption.IGNORE_CASE)
                        .containsMatchIn(raw)
                if (!hasMarker) {
                    val trimmed = raw.trim()
                    val indexRegex = Regex("^\\d{1,3}[._-]?\\s+[A-ZÁÉÍÓÚÑ]", RegexOption.IGNORE_CASE)
                    if (indexRegex.containsMatchIn(trimmed) && trimmed.length < 150) {
                        pending = trimmed.replace(
                            Regex("^\\d{1,3}[._-]?\\s+(?=[A-ZÁÉÍÓÚÑ])", RegexOption.IGNORE_CASE),
                            "",
                        )
                    } else {
                        pending = ""
                    }
                    continue
                }
                val parsed = parseCoverageRow(raw, pending)
                pending = ""
                if (parsed == null) {
                    continue
                }
                val key = DocumentFields.normalizeLine(parsed.name)
                if (!seen.add(key)) {
                    continue
                }
                found.add(parsed)
            }
        }

        if (found.isNotEmpty()) {
            return found
        }

        for (line in lines.take(160)) {
            val normalized = DocumentFields.normalizeLine(line)
            if (normalized.length > 130 || normalized.contains("GASTOS MEDICOS MAYORES")) {
                continue
            }
            if (
                Regex("^(CARATULA|POLIZA|SEGURO DE|DATOS DE|GASTOS MEDICOS MAYORES)").containsMatchIn(normalized) &&
                !Regex("\\d").containsMatchIn(normalized)
            ) {
                continue
            }
            val matchedName = coverageNames.firstOrNull { keywordPresent(normalized, it) } ?: continue
            val key = DocumentFields.normalizeLine(matchedName)
            if (!seen.add(key) || found.size >= 16) {
                continue
            }
            val amount = Regex("\\$?\\s?\\d[\\d.,]*(?:\\s*(?:M\\.N\\.|MXN|USD|EUR|%)|)", RegexOption.IGNORE_CASE)
                .find(line)?.value?.let(DocumentFields::clean)?.take(80).orEmpty()
            val notes = when {
                amount.isEmpty() && Regex("CUBIERTO", RegexOption.IGNORE_CASE).containsMatchIn(line) -> "Cubierto"
                amount.isEmpty() && Regex("AMPARAD[OA]", RegexOption.IGNORE_CASE).containsMatchIn(line) -> "Amparado"
                amount.isEmpty() && Regex("INCLUIDO", RegexOption.IGNORE_CASE).containsMatchIn(line) -> "Incluido"
                amount.isEmpty() && Regex("NO APLICA|N/A", RegexOption.IGNORE_CASE).containsMatchIn(line) -> "No aplica"
                else -> ""
            }
            if (amount.isEmpty() && notes.isEmpty()) {
                continue
            }
            found.add(Coverage(formatCoverageName(matchedName), amount, notes))
        }
        return found
    }

    private fun findCoverageDeductible(lines: List<String>): String {
        val headerIndex = lines.indexOfFirst { isCoverageHeader(it) }
        if (headerIndex < 0) {
            return ""
        }
        val limit = minOf(lines.size, headerIndex + 16)
        for (index in headerIndex + 1 until limit) {
            val raw = lines[index]
            if (coverageStop.containsMatchIn(DocumentFields.normalizeLine(raw))) {
                break
            }
            for (match in Regex("(?<!\\d)(\\d{1,3}(?:[.,]\\d+)?)\\s*%").findAll(raw)) {
                val value = match.groupValues[1].replace(',', '.').toDoubleOrNull() ?: continue
                if (value > 0 && value <= 100) {
                    return "${match.groupValues[1].replace(',', '.')}%"
                }
            }
        }
        return ""
    }

    private fun findTableColumnValue(
        lines: List<String>,
        labels: List<String>,
        validator: (String) -> Boolean,
    ): String {
        val normalizedLabels = labels.map { DocumentFields.normalizeLine(it) }.filter { it.isNotEmpty() }
        for (index in lines.indices) {
            val raw = lines[index]
            val cells = raw.split(Regex("\\s{2,}")).map { it.trim() }.filter { it.isNotEmpty() }
            if (cells.size < 2) {
                continue
            }
            val cellIndex = cells.indexOfFirst { cell -> normalizedLabels.any { DocumentFields.hasLabel(cell, it) } }
            if (cellIndex < 0) {
                continue
            }
            var next = index + 1
            while (next <= index + 3 && next < lines.size) {
                val row = lines[next].trim()
                next += 1
                if (row.isEmpty() || isTableHeader(row)) {
                    continue
                }
                val rowCells = row.split(Regex("\\s{2,}")).map { it.trim() }.filter { it.isNotEmpty() }
                if (rowCells.size > cellIndex) {
                    val candidate = DocumentFields.clean(rowCells[cellIndex])
                    if (candidate.isNotEmpty() && validator(candidate)) {
                        return candidate
                    }
                }
            }
        }
        return ""
    }

    private fun inferProduct(lines: List<String>): String {
        val planNames = Regex("^(?:AMPLIA|AMPLIA PLUS|BASICA|RESTRINGIDA|LIMITADA|TODO RIESGO|INTEGRAL|SUPERIOR|PREFERENTE)$")
        for (raw in lines.take(100)) {
            if (planNames.matches(DocumentFields.normalizeLine(raw))) {
                return DocumentFields.clean(raw)
            }
        }
        for (raw in lines.take(25)) {
            val match = Regex("\\b(?:DEL\\s+)?SEGURO\\s+(?:DE\\s+)?(.{5,80})$", RegexOption.IGNORE_CASE)
                .find(raw) ?: continue
            val candidate = DocumentFields.clean(match.groupValues[1])
                .replace(Regex("[\\s.;:-]+$"), "")
            val words = candidate.split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (candidate.length >= 5 && words.size >= 2) {
                return candidate.take(120)
            }
        }
        return ""
    }

    private fun composeVehicleDescription(description: String, brandValue: String, modelValue: String): String {
        var composed = DocumentFields.clean(description)
            .replace(Regex("\\s*\\.\\s*$"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (composed.isEmpty()) {
            return ""
        }
        val brand = DocumentFields.clean(brandValue)
        val normalizedBrand = DocumentFields.normalizeLine(brand)
        val brandStop = Regex(
            "^(MOTOS?|MOTONETAS?|MOTOCICLETAS?|PARTICULAR|PRIVADO|PUBLICO|CARGA|AUTO|AUTOMOVIL|CAMION|PICKUP)$",
        )
        if (
            brand.isNotEmpty() &&
            brand.length <= 30 &&
            looksLikeShortField(brand) &&
            !brandStop.matches(normalizedBrand) &&
            !DocumentFields.normalizeLine(composed).contains(normalizedBrand)
        ) {
            composed = "$brand $composed"
        }
        val model = DocumentFields.clean(modelValue)
        if (Regex("^\\d{4}$").matches(model) && !Regex("\\b${Regex.escape(model)}\\b").containsMatchIn(composed)) {
            composed = "$composed $model"
        }
        return if (composed.length <= 130) composed else composed.take(130).trim()
    }

    private fun findVehicleDescription(lines: List<String>): String {
        val sectionIndex = lines.indexOfFirst { line ->
            val normalized = DocumentFields.normalizeLine(line)
            Regex("\\b(?:VEHICULO ASEGURADO|DATOS DEL VEHICULO)\\b").containsMatchIn(normalized) &&
                !Regex("\\bDESCRIPCION\\b").containsMatchIn(normalized)
        }
        val scopes = if (sectionIndex >= 0) {
            listOf(lines.subList(sectionIndex, minOf(lines.size, sectionIndex + 45)), lines)
        } else {
            listOf(lines)
        }
        for (scope in scopes) {
            val description = findValidatedValue(
                scope,
                subjectLabels["vehicle"].orEmpty(),
                ::looksLikeVehicleDescription,
            )
            if (description.isEmpty()) {
                continue
            }
            val brand = DocumentFields.cleanExtracted(DocumentFields.findLabeledValue(scope, listOf("MARCA")))
            val model = DocumentFields.cleanExtracted(DocumentFields.findLabeledValue(scope, listOf("MODELO")))
            return composeVehicleDescription(description, brand, model)
        }
        for (raw in lines.take(160)) {
            val match = Regex(
                "\\b((?:19|20)\\d{2})\\s+([A-Za-zÁÉÍÓÚÜÑ][A-Za-z0-9ÁÉÍÓÚÜÑáéíóúüñ .-]{2,40}?)\\s+(?=[A-HJ-NPR-Z0-9]{17}\\b)",
                RegexOption.IGNORE_CASE,
            ).find(raw)
            if (match != null) {
                val vehicle = "${DocumentFields.clean(match.groupValues[2])} ${match.groupValues[1]}"
                    .replace(Regex("\\s+"), " ")
                    .trim()
                if (looksLikeVehicleDescription(vehicle)) {
                    return vehicle
                }
            }
        }
        val brand = DocumentFields.cleanExtracted(DocumentFields.findLabeledValue(lines, listOf("MARCA")))
        val model = DocumentFields.cleanExtracted(DocumentFields.findLabeledValue(lines, listOf("MODELO")))
        val parts = listOf(brand, model)
            .map { DocumentFields.cleanExtracted(it) }
            .filter { it.isNotEmpty() && looksLikeShortField(it) }
        val joined = parts.joinToString(" ").replace(Regex("\\s+"), " ").trim()
        return if (joined.length <= 130) joined else ""
    }

    private fun findLooseVin(lines: List<String>): String {
        for (raw in lines.take(160)) {
            val normalized = DocumentFields.normalizeLine(raw)
            if (
                Regex("\\b(?:POLIZA|FACTURA|CFDI|UUID|FOLIO|CERTIFICADO|TELEFONO|CORREO)\\b")
                    .containsMatchIn(normalized)
            ) {
                continue
            }
            val match = Regex("\\b([A-HJ-NPR-Z0-9]{17})\\b", RegexOption.IGNORE_CASE).find(raw)
            val value = match?.groupValues?.getOrNull(1).orEmpty()
            if (value.isNotEmpty() && Regex("\\d").containsMatchIn(value) && Regex("[A-Z]", RegexOption.IGNORE_CASE).containsMatchIn(value)) {
                return value.uppercase(Locale.US)
            }
        }
        return ""
    }

    private fun findPolicyNumber(lines: List<String>): String {
        val policyBlocked = Regex("(?:TIPO DE POLIZA|DERECHOS DE POLIZA|FOLIO DE POLIZA|PRIMA DE POLIZA|PERIODO DE POLIZA|VIGENCIA DE POLIZA)")
        val usableLines = lines.filter { !policyBlocked.containsMatchIn(DocumentFields.normalizeLine(it)) }
        val direct = findValidatedValue(
            usableLines,
            listOf(
                "NO. DE POLIZA", "NO. POLIZA", "NUMERO DE POLIZA", "POLIZA NUMERO",
                "POLIZA NO", "POLIZA:", "POLIZA",
            ),
            ::looksLikePolicyNumber,
        )
        if (direct.isNotEmpty()) {
            return DocumentFields.clean(direct).replace(Regex("\\s+"), "")
        }
        for (line in usableLines) {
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
                "NUMERO DE CERTIFICADO", "NO. CERTIFICADO", "CERTIFICADO:",
                "NUMERO DE AFILIADO", "NO. AFILIADO", "AFILIADO:",
                "NUMERO DE CONTRATO", "NO. CONTRATO", "CONTRATO:",
                "MEMBER ID", "MIEMBRO",
            ),
            { candidate -> looksLikePolicyNumber(candidate) && candidate != policyNumber },
        )
    }

    private fun cleanAgentName(value: String): String {
        return DocumentFields.clean(value)
            .replace(
                Regex(
                    "\\b(?:TEL\\.?|TELÉFONO|TELEFONO|CEL\\.?|CELULAR)\\s*[:.]?\\s*[\\d\\s().-]{7,}.*$",
                    RegexOption.IGNORE_CASE,
                ),
                "",
            )
            .replace(Regex("^[\\d\\s./–—-]+(?=[A-Za-zÁÉÍÓÚÜÑáéíóúüñ])"), "")
            .replace(Regex("\\s+(?:CORREDURIA|CORREDURÍA|AGENCIA)\\b.*$", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s{2,}"), " ")
            .trim()
    }

    private fun findAgentName(lines: List<String>): String {
        val labels = listOf(
            "NOMBRE DEL AGENTE", "NOMBRE AGENTE", "AGENTE", "ASESOR", "PROMOTOR",
            "CONDUCTO", "NOMBRE DEL MEDIADOR", "MEDIADOR",
        )
        for (index in lines.indices) {
            val raw = lines[index]
            if (Regex("^TIPO MEDIADOR\\b").containsMatchIn(DocumentFields.normalizeLine(raw))) {
                continue
            }
            for (label in labels) {
                if (!DocumentFields.hasLabel(raw, label)) {
                    continue
                }
                val extracted = DocumentFields.valueAfterLabel(raw, label)
                val cleaned = cleanAgentName(extracted)
                if (cleaned.isNotEmpty() && looksLikeName(cleaned)) {
                    return cleaned
                }
                if (extracted.isEmpty()) {
                    val normalizedRaw = DocumentFields.normalizeLine(raw).replace(Regex("[:.\\s]+$"), "")
                    val normalizedLabel = DocumentFields.normalizeLine(label)
                    if (normalizedRaw == normalizedLabel || normalizedRaw.endsWith(" $normalizedLabel")) {
                        var next = index + 1
                        while (next <= index + 2 && next < lines.size) {
                            val candidate = cleanAgentName(DocumentFields.cleanExtracted(lines[next]))
                            if (candidate.isNotEmpty() && looksLikeName(candidate)) {
                                return candidate
                            }
                            next += 1
                        }
                    }
                }
            }
        }
        return ""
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
        val priority = DocumentFields.findPhoneNearLabels(
            lines,
            listOf(
                "REPORTE DE SINIESTROS", "REPORTE DE SINIESTRO", "SINIESTROS", "SINIESTRO",
                "EMERGENCIA", "CENTRAL DE EMERGENCIA", "LINEA DE ATENCION", "24 HORAS", "24 HRS",
            ),
            prefer800 = true,
            window = 6,
        )
        if (priority.isNotEmpty()) {
            return priority
        }
        val labeled = DocumentFields.findPhoneNearLabels(
            lines,
            listOf("ASISTENCIA", "LLAMAR AL"),
            prefer800 = true,
        )
        if (labeled.isNotEmpty()) {
            return labeled
        }
        val phones = lines.flatMap { line ->
            Regex("(?:\\+?\\d[\\d\\s().-]{8,}\\d)").findAll(line).map { it.value }.toList()
        }.mapNotNull { DocumentFields.parsePhone(it).takeIf(String::isNotEmpty) }
        return phones.firstOrNull { DocumentFields.digitsOnly(it).startsWith("800") }.orEmpty()
    }

    private fun firstDateNearLines(lines: List<String>, labels: List<String>): String {
        val normalizedLabels = labels.map { DocumentFields.normalizeLine(it) }.filter { it.isNotEmpty() }
        for (index in lines.indices) {
            val raw = lines[index]
            if (normalizedLabels.none { DocumentFields.hasLabel(raw, it) }) {
                continue
            }
            val dates = DocumentFields.datesIn(raw)
            if (dates.isNotEmpty()) {
                return dates.first()
            }
            var next = index + 1
            while (next <= index + 2 && next < lines.size) {
                val found = DocumentFields.datesIn(lines[next])
                if (found.isNotEmpty()) {
                    return found.first()
                }
                next += 1
            }
        }
        return ""
    }

    private fun lastDateNearLines(lines: List<String>, labels: List<String>): String {
        val normalizedLabels = labels.map { DocumentFields.normalizeLine(it) }.filter { it.isNotEmpty() }
        for (index in lines.indices) {
            val raw = lines[index]
            if (normalizedLabels.none { DocumentFields.hasLabel(raw, it) }) {
                continue
            }
            val dates = DocumentFields.datesIn(raw)
            if (dates.isNotEmpty()) {
                return dates.last()
            }
            var next = index + 1
            while (next <= index + 2 && next < lines.size) {
                val found = DocumentFields.datesIn(lines[next])
                if (found.isNotEmpty()) {
                    return found.last()
                }
                next += 1
            }
        }
        return ""
    }

    private fun findValiditySequence(lines: List<String>): Pair<String, String>? {
        for (index in lines.indices) {
            val normalized = DocumentFields.normalizeLine(lines[index])
            if (!Regex("\\bDESDE\\b").containsMatchIn(normalized) || !Regex("\\bHASTA\\b").containsMatchIn(normalized)) {
                continue
            }
            var dates = DocumentFields.datesIn(lines[index])
            if (dates.size < 2) {
                var next = index + 1
                while (next <= index + 6 && next < lines.size) {
                    val found = DocumentFields.datesIn(lines[next])
                    if (found.size >= 2) {
                        dates = found
                        break
                    }
                    next += 1
                }
            }
            if (dates.size >= 3) {
                return dates[dates.size - 2] to dates[dates.size - 1]
            }
            if (dates.size == 2) {
                return dates[0] to dates[1]
            }
        }
        return null
    }

    private fun findValidityRange(lines: List<String>): Pair<String, String> {
        findValiditySequence(lines)?.let { (from, until) ->
            if (from.isNotEmpty() && until.isNotEmpty()) {
                return from to until
            }
        }
        for (line in lines) {
            val normalized = DocumentFields.normalizeLine(line)
            if (!Regex("\\bVIGENCIA\\b|\\bPOLICY PERIOD\\b").containsMatchIn(normalized)) {
                continue
            }
            val dates = DocumentFields.datesIn(line)
            if (dates.size >= 2) {
                return dates[0] to dates[1]
            }
        }
        var validFrom = firstDateNearLines(
            lines,
            listOf(
                "VIGENCIA DESDE", "DESDE LAS 12", "FECHA DE INICIO DE VIGENCIA",
                "INICIO DE VIGENCIA", "VIGENCIA DE", "INICIO DE COBERTURA",
                "FECHA DE INICIO", "DESDE",
            ),
        )
        var validUntil = lastDateNearLines(
            lines,
            listOf(
                "VIGENCIA HASTA", "HASTA LAS 12", "FECHA DE FIN DE VIGENCIA",
                "FIN DE VIGENCIA", "FECHA DE VENCIMIENTO", "VENCIMIENTO",
                "TERMINO DE COBERTURA", "FIN DE COBERTURA", "FECHA DE FIN", "HASTA",
            ),
        )
        if (validFrom.isEmpty() || validUntil.isEmpty()) {
            val general = DocumentFields.findDateNearLabels(lines, listOf("VIGENCIA"))
            if (validFrom.isEmpty()) {
                validFrom = general.start
            }
            if (validUntil.isEmpty()) {
                validUntil = general.end
            }
        }
        return validFrom to validUntil
    }

    private fun buildSubjectList(
        category: String,
        lines: List<String>,
        insuredSum: String,
        product: String,
    ): List<Subject> {
        val sourceLines = lines.take(180)
        val subjects = mutableListOf<Subject>()
        when (category) {
            "auto", "motorcycle" -> {
                addSubject(subjects, "vehicle", findVehicleDescription(sourceLines))
                addSubject(
                    subjects,
                    "plate",
                    findValidatedValue(sourceLines, subjectLabels["plate"].orEmpty(), ::looksLikePlate),
                )
                addSubject(
                    subjects,
                    "vin",
                    findValidatedValue(sourceLines, subjectLabels["vin"].orEmpty(), ::looksLikeVin)
                        .ifEmpty { findLooseVin(sourceLines) },
                )
                addSubject(
                    subjects,
                    "engine",
                    findValidatedValue(sourceLines, subjectLabels["engine"].orEmpty(), ::looksLikeEngine),
                )
                addSubject(
                    subjects,
                    "color",
                    findValidatedValue(sourceLines, subjectLabels["color"].orEmpty(), ::looksLikeShortField),
                )
                addSubject(
                    subjects,
                    "use",
                    findValidatedValue(sourceLines, subjectLabels["use"].orEmpty(), ::looksLikeShortField),
                )
            }
            "home" -> {
                addSubject(subjects, "address", DocumentFields.findLabeledValue(sourceLines, subjectLabels["address"].orEmpty()))
                addSubject(
                    subjects,
                    "property_type",
                    DocumentFields.findLabeledValue(sourceLines, subjectLabels["property_type"].orEmpty()),
                )
                addSubject(subjects, "contents", DocumentFields.findLabeledValue(sourceLines, subjectLabels["contents"].orEmpty()))
                addSubject(subjects, "mortgage", DocumentFields.findLabeledValue(sourceLines, subjectLabels["mortgage"].orEmpty()))
            }
            "life" -> {
                addSubject(
                    subjects,
                    "beneficiaries",
                    extractSection(sourceLines, subjectLabels["beneficiaries"].orEmpty(), 4),
                )
                addSubject(subjects, "sum", insuredSum)
            }
            "travel" -> {
                addSubject(
                    subjects,
                    "destination",
                    DocumentFields.findLabeledValue(sourceLines, subjectLabels["destination"].orEmpty()),
                )
                addSubject(
                    subjects,
                    "travel_dates",
                    DocumentFields.findLabeledValue(sourceLines, subjectLabels["travel_dates"].orEmpty()),
                )
                addSubject(
                    subjects,
                    "passengers",
                    DocumentFields.findLabeledValue(sourceLines, subjectLabels["passengers"].orEmpty()),
                )
            }
            "pet" -> {
                addSubject(subjects, "pet", DocumentFields.findLabeledValue(sourceLines, subjectLabels["pet"].orEmpty()))
                addSubject(subjects, "species", DocumentFields.findLabeledValue(sourceLines, subjectLabels["species"].orEmpty()))
                addSubject(subjects, "breed", DocumentFields.findLabeledValue(sourceLines, subjectLabels["breed"].orEmpty()))
                addSubject(
                    subjects,
                    "microchip",
                    DocumentFields.findLabeledValue(sourceLines, subjectLabels["microchip"].orEmpty()),
                )
            }
            "business" -> {
                addSubject(subjects, "business", DocumentFields.findLabeledValue(sourceLines, subjectLabels["business"].orEmpty()))
                val address = DocumentFields.findLabeledValue(sourceLines, listOf("SITUACION DEL RIESGO"))
                    .ifEmpty { DocumentFields.findLabeledValue(sourceLines, subjectLabels["address"].orEmpty()) }
                addSubject(subjects, "address", address)
                val activity = DocumentFields.findLabeledValue(sourceLines, subjectLabels["activity"].orEmpty())
                    .replace(Regex("^\\d{4,}\\s*"), "")
                addSubject(subjects, "activity", activity)
            }
            "health", "major_medical" -> {
                addSubject(subjects, "plan", product)
                addSubject(subjects, "network", DocumentFields.findLabeledValue(sourceLines, subjectLabels["network"].orEmpty()))
                addSubject(
                    subjects,
                    "dependents",
                    DocumentFields.findLabeledValue(sourceLines, subjectLabels["dependents"].orEmpty()),
                )
                addSubject(
                    subjects,
                    "deductible",
                    DocumentFields.findAmountNearLabels(sourceLines, subjectLabels["deductible"].orEmpty()),
                )
                addSubject(subjects, "coinsurance", findPercentage(sourceLines, subjectLabels["coinsurance"].orEmpty()))
                addSubject(
                    subjects,
                    "coinsurance_cap",
                    DocumentFields.findAmountNearLabels(sourceLines, subjectLabels["coinsurance_cap"].orEmpty()),
                )
            }
            else -> addSubject(subjects, "sum", insuredSum)
        }
        return subjects
    }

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

        val rawProduct = DocumentFields.cleanExtracted(
            DocumentFields.findLabeledValue(
                lines,
                listOf("PLAN DE SEGURO", "TIPO DE PLAN", "PLAN CONTRATADO", "PRODUCTO", "PAQUETE", "COBERTURA", "PLAN"),
            ),
        ).replace(
            Regex("\\s+(?:PAGOS SUBSECUENTES|RECARGOS|PRIMA NETA|PRIMA TOTAL|GASTOS|I\\.?V\\.?A\\.?).*$", RegexOption.IGNORE_CASE),
            "",
        )
        val product = rawProduct.take(120).ifEmpty { inferProduct(lines) }

        val policyNumber = findPolicyNumber(lines)
        val memberId = findMemberNumber(lines, policyNumber)

        var holder = findValidatedValue(
            lines,
            listOf("NOMBRE DEL ASEGURADO", "ASEGURADO TITULAR", "ASEGURADO", "TITULAR", "PACIENTE"),
            ::looksLikeName,
        )
        if (holder.isEmpty()) {
            holder = findTableColumnValue(lines, listOf("NOMBRE"), ::looksLikeName)
        }
        if (holder.isEmpty()) {
            holder = findValidatedValue(
                lines,
                listOf("NOMBRE DEL CONTRATANTE", "CONTRATANTE", "PROPIETARIO/CONTRATANTE", "TOMADOR"),
                ::looksLikeName,
            )
        }

        val (validFrom, validUntil) = findValidityRange(lines)

        val nextPaymentDate = DocumentFields.findDateNearLabels(
            lines,
            listOf(
                "FECHA LIMITE DE PAGO", "PAGUE ANTES DE", "PROXIMO PAGO", "SIGUIENTE PAGO",
                "FECHA DE PAGO", "PROXIMO VENCIMIENTO", "FECHA DE RENOVACION",
            ),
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
            listOf(
                "TELEFONO DEL AGENTE", "TEL DEL AGENTE", "AGENTE", "ASESOR", "PROMOTOR",
                "AJUSTADOR", "TELF. MEDIADOR", "TELF MEDIADOR", "TEL. MEDIADOR",
                "TELEFONO MEDIADOR", "MEDIADOR",
            ),
        )
        val agentName = findAgentName(lines)

        val email = DocumentFields.parseEmail(text)
        val website = DocumentFields.parseWebsite(text)

        val coverages = extractCoverages(lines)
        val coverageInsuredSum = coverages.firstOrNull { it.amount.isNotBlank() }?.amount.orEmpty()

        val premium = findAmountByPriority(
            lines,
            listOf(
                "PRIMA TOTAL ANUAL", "PRIMA TOTAL", "TOTAL A PAGAR", "IMPORTE POR PAGAR",
                "TOTAL POLIZA", "PRIMA ANUAL", "PRIMA NETA ANUAL", "PRIMA NETA", "PRIMA",
            ),
        )
        val insuredSum = DocumentFields.findAmountNearLabels(
            lines,
            listOf("SUMA ASEGURADA", "BENEFICIO MAXIMO", "LIMITE MAXIMO DE RESPONSABILIDAD", "SUMA ASEGURADA TOTAL"),
        ).ifEmpty { coverageInsuredSum }
        val deductibleAmount = DocumentFields.findAmountNearLabels(lines, listOf("DEDUCIBLE"))
        val deductiblePercent = if (deductibleAmount.isEmpty()) findCoverageDeductible(lines) else ""
        val coinsurance = findPercentage(lines, listOf("COASEGURO"))
        val coinsuranceCap = DocumentFields.findAmountNearLabels(lines, listOf("TOPE DE COASEGURO"))
        val deductible = listOf(
            deductibleAmount.ifEmpty { deductiblePercent },
            if (coinsurance.isNotEmpty()) "Coaseguro $coinsurance" else "",
            if (coinsuranceCap.isNotEmpty()) "Tope $coinsuranceCap" else "",
        ).filter { it.isNotBlank() }.joinToString(" · ").take(120)

        var frequencyValue = DocumentFields.findLabeledValue(
            lines,
            listOf("FRECUENCIA DE PAGO", "FORMA DE PAGO", "PERIODICIDAD"),
        )
        val paymentFrequency = DocumentFields.paymentFrequencyFrom(frequencyValue)
            .ifEmpty { DocumentFields.paymentFrequencyFrom(text) }
        val currencyLabel = DocumentFields.cleanExtracted(DocumentFields.findLabeledValue(lines, listOf("MONEDA")))
        val currency = DocumentFields.currencyFrom(currencyLabel)
            .ifEmpty { DocumentFields.currencyFrom(premium) }
            .ifEmpty { DocumentFields.currencyFrom(insuredSum) }
            .ifEmpty { DocumentFields.currencyFrom(text) }
            .ifEmpty { "MXN" }

        val subject = buildSubjectList(category, lines, insuredSum, product)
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
}
