package app.mypass

import java.text.Normalizer
import java.time.LocalDate
import java.util.Locale
import kotlin.math.min

object DocumentFields {
    data class DateRange(val start: String = "", val end: String = "")
    data class LabelMatch(val start: Int, val end: Int)

    private val months = mapOf(
        "ENE" to 1, "ENERO" to 1, "JAN" to 1, "JANUARY" to 1,
        "FEB" to 2, "FEBRERO" to 2, "FEBRUARY" to 2,
        "MAR" to 3, "MARZO" to 3, "MARCH" to 3,
        "ABR" to 4, "ABRIL" to 4, "APR" to 4, "APRIL" to 4,
        "MAY" to 5, "MAYO" to 5,
        "JUN" to 6, "JUNIO" to 6, "JUNE" to 6,
        "JUL" to 7, "JULIO" to 7, "JULY" to 7,
        "AGO" to 8, "AGOSTO" to 8, "AUG" to 8, "AUGUST" to 8,
        "SEP" to 9, "SEPT" to 9, "SET" to 9, "SEPTIEMBRE" to 9, "SEPTEMBER" to 9,
        "OCT" to 10, "OCTUBRE" to 10, "OCTOBER" to 10,
        "NOV" to 11, "NOVIEMBRE" to 11, "NOVEMBER" to 11,
        "DIC" to 12, "DICIEMBRE" to 12, "DEC" to 12, "DECEMBER" to 12,
    )

    private val providers = listOf(
        "GNP" to listOf("GNP", "GRUPO NACIONAL PROVINCIAL"),
        "MAPFRE" to listOf("MAPFRE"),
        "AXA" to listOf("AXA"),
        "Quálitas" to listOf("QUALITAS", "QUÁLITAS"),
        "HDI" to listOf("HDI"),
        "Zurich" to listOf("ZURICH", "ZÜRICH"),
        "MetLife" to listOf("METLIFE"),
        "Allianz" to listOf("ALLIANZ"),
        "Generali" to listOf("GENERALI"),
        "Inbursa" to listOf("INBURSA"),
        "Banorte" to listOf("BANORTE"),
        "BBVA" to listOf("BBVA"),
        "Santander" to listOf("SANTANDER"),
        "Sura" to listOf("SURA", "SEGUROS SURA"),
        "ABA" to listOf("ABA SEGUROS", "ABA"),
        "Chubb" to listOf("CHUBB"),
        "Compañía Mexicana de Seguros" to listOf(
            "COMPAÑÍA MEXICANA DE SEGUROS", "COMPANIA MEXICANA DE SEGUROS", "MEXICANA DE SEGUROS",
        ),
        "Thona Seguros" to listOf("THONA SEGUROS", "THONA"),
        "Seguros Mundial" to listOf("SEGUROS MUNDIAL", "MUNDIAL"),
        "ANA Seguros" to listOf(
            "A.N.A. COMPAÑÍA DE SEGUROS", "A.N.A. COMPANIA DE SEGUROS",
            "ANA COMPAÑÍA DE SEGUROS", "ANA COMPANIA DE SEGUROS",
            "A.N.A. SEGUROS", "ANA SEGUROS", "A.N.A.", "ANA",
        ),
        "Sompo" to listOf("SOMPO"),
        "Tokio Marine" to listOf("TOKIO MARINE"),
        "Seguros Monterrey" to listOf("SEGUROS MONTERREY", "MONTERREY NEW YORK LIFE"),
        "New York Life" to listOf("NEW YORK LIFE"),
        "Principal" to listOf("PRINCIPAL"),
        "Skandia" to listOf("SKANDIA"),
        "Pan American Life" to listOf("PAN AMERICAN LIFE", "PANAMERICAN LIFE"),
        "General de Seguros" to listOf("GENERAL DE SEGUROS"),
        "La Latinoamericana" to listOf("LA LATINOAMERICANA", "LATINOAMERICANA"),
        "Seguros Atlas" to listOf("SEGUROS ATLAS", "ATLAS"),
    )

    private val fieldLabelNames = listOf(
        "VIGENCIA", "INCISO", "ENDOSO", "ASEGURADO", "PAQUETE", "PROPIETARIO/CONTRATANTE",
        "PROPIETARIO", "CONTRATANTE", "DOMICILIO", "C.P.", "TELEFONO", "R.F.C.", "RFC",
        "REFERENCIA", "CONDUCTO", "FECHA DE EMISION", "POLIZA ANTERIOR", "CLAVE INTERNA DEL AGENTE",
        "DESCRIPCION DEL VEHICULO", "MODELO", "MARCA", "CAPACIDAD", "MOTOR", "SERVICIO", "PLACAS",
        "PLACA", "USO", "INSPECCION VEHICULAR REQUERIDA", "CLAVE VEHICULAR", "TIPO", "CLAVE",
        "CARGA", "NO.MOTOR", "COLOR", "SERIE", "VIN", "PLAZO DE PAGO", "PAGUE ANTES DE",
        "FECHA LIMITE DE PAGO", "CANAL DE VENTA", "AGENTE", "TEL", "CORREO", "EMAIL",
        "NOMBRE DEL AGENTE", "NOMBRE DEL ASEGURADO", "NOMBRE DEL CONTRATANTE", "CLIENTE",
        "NO.CLIENTE", "NO. CLIENTE", "NO. DE CLIENTE", "FECHA DE EXPEDICION", "DESDE", "HASTA", "POLIZA",
        "NO. DE POLIZA", "INCISO NO.", "NO. INCISO", "NO. DE ENDOSO", "RECIBO", "EDAD", "SEXO", "DURACION",
        "SOLICITUD", "NUMERO DE POLIZA", "MONEDA", "FORMA DE PAGO", "FRECUENCIA DE PAGO",
        "PRIMA NETA", "PRIMA TOTAL", "GASTOS", "I.V.A.", "IVA", "RECARGOS", "BONIFICACION",
        "PAGOS SUBSECUENTES", "INICIAL", "SUBSECUENTE", "DEDUCIBLE", "COASEGURO",
        "TOPE DE COASEGURO", "SUMA ASEGURADA", "COBERTURA", "PLAN", "PRODUCTO",
        "FECHA DE NACIMIENTO", "NOMBRE", "DIRECCION", "CURP", "TIPO DE SANGRE", "GRUPO SANGUINEO",
        "ALERGIAS", "DIAGNOSTICO", "MEDICO TRATANTE", "OBSERVACIONES", "NOTAS", "TITULAR",
        "PACIENTE", "ASEGURADORA", "BENEFICIARIO", "BENEFICIARIOS", "DESTINO", "PASAJEROS",
        "MASCOTA", "RAZA", "ESPECIE", "CILINDRAJE", "FECHA DE INICIO", "FECHA DE FIN",
        "INICIO DE COBERTURA", "TERMINO DE COBERTURA", "FIN DE COBERTURA", "IMPORTE POR PAGAR",
        "PRIMA TOTAL ANUAL", "PRIMA NETA ANUAL", "TOTAL POLIZA", "SUBRAMO", "TIPO DE POLIZA",
        "FOLIO DE COTIZACION", "METODO DE PAGO", "POBLACION", "GENERO", "OCUPANTES",
        "PROCEDENCIA", "CIRCULA EN", "SITUACION DEL RIESGO", "ACTIVIDAD", "TOMADOR",
        "ASEGURADOR", "MEDIADOR", "TIPO MEDIADOR", "TELF. MEDIADOR", "FAX MEDIADOR",
        "NO. POLIZA", "CORREO ELECTRONICO", "FECHA DE EXPEDICION", "FECHA DE EMISION",
        "FECHA DE NACIMIENTO", "CONDUCTOR HABITUAL", "BENEFICIARIO PREFERENTE", "DESDE", "HASTA",
        "NO. DE POLIZA", "INCISO NO.", "NO. INCISO", "NO. DE ENDOSO", "RECIBO", "EDAD", "SEXO",
        "DURACION", "SOLICITUD", "NO.CLIENTE", "NO. CLIENTE", "NO. DE CLIENTE",
    )

    private val fieldLabelPattern = Regex(
        "(?:^|\\s)(?:" + fieldLabelNames
            .map { label -> normalize(label).trim().split(Regex("\\s+")).joinToString("\\s+") { Regex.escape(it) } }
            .sortedByDescending { it.length }
            .joinToString("|") + ")\\s*:",
    )

    private val doubleSpaceRegex = Regex("\\s{2,}")
    private val doubleSpaceBeforeTextRegex = Regex("\\s{2,}(?=\\S)")

    fun normalize(value: String?): String {
        val spaced = (value ?: "").replace('\u00a0', ' ').replace("\r", "\n")
        val decomposed = Normalizer.normalize(spaced, Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{Mn}+"), "").uppercase(Locale.US)
    }

    fun normalizeLine(value: String?): String {
        return normalize(value).replace(Regex("\\s+"), " ").trim()
    }

    fun lines(text: String?): List<String> {
        return (text ?: "")
            .replace('\u00a0', ' ')
            .replace("\r", "\n")
            .replace("\u000c", "\n")
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    fun clean(value: String?): String {
        return (value ?: "")
            .replace(Regex("^[\\s:;,\\-–—]+"), "")
            .replace(Regex("[\\s:;,\\-–—]+$"), "")
            .replace(Regex("\\s{2,}"), " ")
            .trim()
    }

    fun cleanExtracted(value: String?): String {
        val text = clean(value)
        val colon = text.indexOf(':')
        return if (colon in 1..39) clean(text.substring(colon + 1)) else text
    }

    fun digitsOnly(value: String?): String = (value ?: "").replace(Regex("\\D"), "")

    private fun monthNumber(value: String): Int {
        return months[normalize(value).replace(".", "").trim()] ?: 0
    }

    private fun isoDate(year: Int, month: Int, day: Int): String {
        if (month !in 1..12 || day !in 1..31) {
            return ""
        }
        val fullYear = when {
            year < 100 -> year + if (year > 70) 1900 else 2000
            else -> year
        }
        return runCatching { LocalDate.of(fullYear, month, day).toString() }.getOrDefault("")
    }

    fun datesIn(value: String?): List<String> {
        val text = normalize(value).replace(Regex("\\s+"), " ")
        if (text.isBlank()) {
            return emptyList()
        }

        data class Found(val start: Int, val end: Int, val iso: String)

        val found = mutableListOf<Found>()
        fun add(regex: Regex, build: (MatchResult) -> String) {
            for (match in regex.findAll(text)) {
                val iso = build(match)
                if (iso.isBlank()) {
                    continue
                }
                found.add(Found(match.range.first, match.range.last + 1, iso))
            }
        }

        add(Regex("\\bD\\s*(\\d{1,2})\\s*M\\s*(\\d{1,2})\\s*A\\s*(\\d{4})\\b")) { match ->
            isoDate(match.groupValues[3].toInt(), match.groupValues[2].toInt(), match.groupValues[1].toInt())
        }
        add(Regex("\\b(\\d{4})[\\s/.-]+(\\d{1,2})[\\s/.-]+(\\d{1,2})\\b")) { match ->
            isoDate(match.groupValues[1].toInt(), match.groupValues[2].toInt(), match.groupValues[3].toInt())
        }
        add(Regex("\\b(\\d{1,2})\\s+DE\\s+([A-Z]{3,9})\\s+DE\\s+(\\d{4})\\b")) { match ->
            isoDate(match.groupValues[3].toInt(), monthNumber(match.groupValues[2]), match.groupValues[1].toInt())
        }
        add(Regex("\\b(\\d{1,2})[\\s/.-]+([A-Z]{3,9})[\\s/.-]+(\\d{2,4})\\b")) { match ->
            isoDate(match.groupValues[3].toInt(), monthNumber(match.groupValues[2]), match.groupValues[1].toInt())
        }
        add(Regex("\\b([A-Z]{3,9})[\\s/.-]+(\\d{1,2}),?[\\s/.-]+(\\d{2,4})\\b")) { match ->
            isoDate(match.groupValues[3].toInt(), monthNumber(match.groupValues[1]), match.groupValues[2].toInt())
        }
        add(Regex("\\b(\\d{1,2})[\\s/.-]+(\\d{1,2})[\\s/.-]+(\\d{2,4})\\b")) { match ->
            isoDate(match.groupValues[3].toInt(), match.groupValues[2].toInt(), match.groupValues[1].toInt())
        }

        val result = mutableListOf<Found>()
        for (entry in found.sortedBy { it.start }) {
            if (result.none { entry.start >= it.start && entry.start < it.end }) {
                result.add(entry)
            }
        }
        return result.map { it.iso }
    }

    fun parseDate(value: String?): String = datesIn(value).firstOrNull().orEmpty()

    fun parseDateRange(value: String?): DateRange {
        val dates = datesIn(value)
        return DateRange(dates.getOrElse(0) { "" }, dates.getOrElse(1) { "" })
    }

    fun phonesIn(value: String?): List<String> {
        val text = value ?: ""
        val regex = Regex("(?:\\+?\\d{1,3}[\\s.-]?)?(?:\\(\\d{2,4}\\)[\\s.-]?)?\\d{2,4}[\\s.-]?\\d{3,4}[\\s.-]?\\d{2,4}")
        return regex.findAll(text).mapNotNull { match ->
            val raw = match.value.trim()
            val digits = digitsOnly(raw)
            if (digits.length !in 9..15) {
                return@mapNotNull null
            }
            if (Regex("^\\d{4}[-/.]\\d{1,2}[-/.]\\d{1,2}$").matches(raw)) {
                return@mapNotNull null
            }
            raw.replace(Regex("\\s+"), " ")
        }.toList()
    }

    fun parsePhone(value: String?): String = phonesIn(value).firstOrNull().orEmpty()

    fun parseEmail(value: String?): String {
        val match = Regex("[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}", RegexOption.IGNORE_CASE)
            .find(value ?: "")
        return match?.value?.lowercase(Locale.US).orEmpty()
    }

    fun parseWebsite(value: String?): String {
        val text = (value ?: "")
            .replace(Regex("[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}", RegexOption.IGNORE_CASE), " ")
        data class Candidate(val value: String, val score: Int, val index: Int)

        val candidates = mutableListOf<Candidate>()
        val regex = Regex(
            "(?:https?://|www\\.)[^\\s<>\"')]+|(?<!@)\\b(?:[a-z0-9-]+\\.)+(?:com\\.mx|com|mx|net|org|gob\\.mx|edu\\.mx)(?:/[^\\s<>\"')]*)?",
            RegexOption.IGNORE_CASE,
        )
        for (match in regex.findAll(text)) {
            val cleaned = match.value.replace(Regex("[.,;]+$"), "")
            if (cleaned.isBlank() || cleaned.contains("@")) {
                continue
            }
            val normalized = cleaned.replace(Regex("^https?://", RegexOption.IGNORE_CASE), "")
            val queryPenalty = if (normalized.contains("?")) 100 else 0
            val deepPathPenalty = if (normalized.split('/').size > 3) 20 else 0
            candidates.add(Candidate(cleaned, queryPenalty + deepPathPenalty, match.range.first))
        }
        if (candidates.isEmpty()) {
            return ""
        }
        return candidates.sortedWith(compareBy<Candidate> { it.score }.thenBy { it.index }).first().value
    }

    fun currencyFrom(value: String?): String {
        val text = normalize(value)
        return when {
            Regex("\\b(USD|DLS|DOLARES|U\\.S\\.)\\b|US\\$").containsMatchIn(text) -> "USD"
            Regex("\\bEUR\\b|EUROS").containsMatchIn(text) -> "EUR"
            Regex("\\bMXN\\b|M\\.N\\.|PESOS|MONEDA NACIONAL|\\bNACIONAL\\b").containsMatchIn(text) -> "MXN"
            else -> ""
        }
    }

    fun paymentFrequencyFrom(value: String?): String {
        val text = normalize(value)
        return when {
            Regex("\\bMENSUAL\\b").containsMatchIn(text) -> "monthly"
            Regex("\\bTRIMESTRAL\\b").containsMatchIn(text) -> "quarterly"
            Regex("\\bSEMESTRAL\\b").containsMatchIn(text) -> "semiannual"
            Regex("\\bANUAL\\b|\\bANUALIDAD\\b").containsMatchIn(text) -> "annual"
            Regex("\\bUNICO\\b|\\bCONTADO\\b|\\bPAGO UNICO\\b").containsMatchIn(text) -> "single"
            else -> ""
        }
    }

    fun matchProvider(text: String?): String {
        val normalized = normalize(text)
        var best = ""
        var bestLength = 0
        for ((name, aliases) in providers) {
            for (alias in aliases) {
                val normalizedAlias = normalize(alias)
                val pattern = Regex("(^|[^A-Z0-9])${Regex.escape(normalizedAlias)}([^A-Z0-9]|$)")
                if (pattern.containsMatchIn(normalized) && normalizedAlias.length > bestLength) {
                    best = name
                    bestLength = normalizedAlias.length
                }
            }
        }
        return best
    }

    fun findLabelMatch(raw: String, label: String): LabelMatch? {
        val normalizedLabel = normalizeLine(label)
        if (normalizedLabel.isEmpty()) {
            return null
        }
        val upper = normalize(raw)
        val escaped = normalizedLabel.split(Regex("\\s+")).joinToString("\\s+") { Regex.escape(it) }
        val startBoundary = Regex("^[A-Z0-9]").containsMatchIn(normalizedLabel)
        val endBoundary = Regex("[A-Z0-9]$").containsMatchIn(normalizedLabel)
        val pattern = buildString {
            if (startBoundary) {
                append("(^|[^A-Z0-9])")
            }
            append(escaped)
            if (endBoundary) {
                append("(?![A-Z0-9])")
            }
        }
        val match = Regex(pattern).find(upper) ?: return null
        val prefixLength = if (startBoundary) {
            match.groups[1]?.value?.length ?: 0
        } else {
            0
        }
        return LabelMatch(match.range.first + prefixLength, match.range.last + 1)
    }

    fun hasLabel(raw: String, label: String): Boolean = findLabelMatch(raw, label) != null

    private fun isSeparatorChar(char: Char?): Boolean {
        return char != null && (char.isWhitespace() || char in ":.;#*-–—")
    }

    private fun isLabelSeparator(char: Char?): Boolean {
        return char != null && char in ":.;#*-–—"
    }

    fun valueAfterLabel(raw: String, label: String, allowWhitespace: Boolean = false): String {
        val match = findLabelMatch(raw, label) ?: return ""
        val labelRaw = raw.substring(match.start, match.end)
        val immediateChar = raw.getOrNull(match.end)
        val whitespace = raw.substring(match.end).takeWhile { it.isWhitespace() }
        val nextChar = raw.getOrNull(match.end + whitespace.length)
        val labelEndsSeparator = isLabelSeparator(labelRaw.lastOrNull())
        val explicitSeparator = isLabelSeparator(immediateChar) || isLabelSeparator(nextChar)
        val beforeLabel = raw.substring(0, match.start)
        val startsLine = match.start <= 3 ||
            Regex("\\s{2,}$").containsMatchIn(beforeLabel) ||
            beforeLabel.isBlank()
        if (!allowWhitespace && !labelEndsSeparator && !explicitSeparator && whitespace.length < 2 && !startsLine) {
            return ""
        }
        var cursor = match.end
        while (cursor < raw.length && isSeparatorChar(raw[cursor])) {
            cursor += 1
        }
        if (cursor >= raw.length) {
            return ""
        }
        val tailRaw = raw.substring(cursor)
        if (!allowWhitespace && !labelEndsSeparator && !explicitSeparator && whitespace.length < 2) {
            val firstWord = DocumentFields.normalizeLine(
                Regex("^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ]+").find(tailRaw)?.value.orEmpty(),
            )
            if (Regex("^(DE|DEL|LA|EL|LOS|LAS|PARA|POR|Y|E|EN|A|AL)$").matches(firstWord)) {
                return ""
            }
        }
        val tailNorm = normalize(tailRaw)
        var boundary = tailRaw.length
        fieldLabelPattern.find(tailNorm)?.let { boundary = min(boundary, it.range.first) }
        doubleSpaceRegex.find(tailRaw)?.let { boundary = min(boundary, it.range.first) }
        val value = clean(tailRaw.substring(0, boundary))
        return if (value.isNotEmpty() && !looksLikeOnlyLabel(value)) value else ""
    }

    private fun looksLikeOnlyLabel(value: String): Boolean {
        val normalized = normalizeLine(value)
        return normalized.endsWith(":") ||
            Regex("^(NOMBRE|DOMICILIO|DIRECCION|RFC|CURP|TEL|TELEFONO|CORREO|FECHA|VIGENCIA|POLIZA|CERTIFICADO|AGENTE|PRIMA|SUMA|DEDUCIBLE|COASEGURO)$")
                .matches(normalized)
    }

    fun isTableHeader(value: String): Boolean {
        val normalized = normalizeLine(value)
        if (Regex("\\d").containsMatchIn(normalized)) {
            return false
        }
        val words = listOf(
            "COBERTURAS", "LIMITE MAXIMO", "DEDUCIBLES", "PRIMA", "SUMA ASEGURADA",
            "BENEFICIO MAXIMO", "DEDUCIBLE", "COASEGURO",
        )
        return words.count { normalized.contains(it) } >= 2
    }

    private fun canReadNextLineValue(raw: String, label: String): Boolean {
        val match = findLabelMatch(raw, label) ?: return false
        val after = raw.substring(match.end).trim()
        if (match.start <= 3 || raw.substring(0, match.start).isBlank()) {
            return after.isEmpty() || after.startsWith("(") || after == ":"
        }
        if (after.isNotEmpty() && !after.startsWith("(")) {
            return false
        }
        if (raw.contains(':')) {
            return false
        }
        val words = Regex("[A-Za-zÁÉÍÓÚÜÑáéíóúüñ]+").findAll(raw).map { it.value }.toList()
        if (words.isEmpty()) {
            return false
        }
        val capitalized = words.count { Regex("^[A-ZÁÉÍÓÚÜÑ]").containsMatchIn(it) }
        return capitalized >= 2 && capitalized.toDouble() / words.size >= 0.5
    }

    fun findLabeledValue(
        lines: List<String>,
        labels: List<String>,
        allowNextLine: Boolean = true,
        maxNextLines: Int = 2,
        reject: ((String) -> Boolean)? = null,
    ): String {
        val normalizedLabels = labels.map { normalizeLine(it) }.filter { it.isNotEmpty() }
        for (raw in lines) {
            if (isTableHeader(raw)) {
                continue
            }
            for (label in normalizedLabels) {
                if (!hasLabel(raw, label)) {
                    continue
                }
                val sameLine = valueAfterLabel(raw, label)
                if (sameLine.isNotEmpty() && !looksLikeOnlyLabel(sameLine)) {
                    val candidate = cleanExtracted(sameLine)
                    if (candidate.isNotEmpty() && reject?.invoke(candidate) != true) {
                        return candidate
                    }
                }
            }
        }
        if (!allowNextLine) {
            return ""
        }
        for (index in lines.indices) {
            val raw = lines[index]
            if (isTableHeader(raw)) {
                continue
            }
            for (label in normalizedLabels) {
                if (!hasLabel(raw, label)) {
                    continue
                }
                val sameLine = valueAfterLabel(raw, label)
                if (sameLine.isNotEmpty() && !looksLikeOnlyLabel(sameLine)) {
                    continue
                }
                if (!canReadNextLineValue(raw, label)) {
                    continue
                }
                var next = index + 1
                while (next <= index + maxNextLines && next < lines.size) {
                    val candidate = lines[next].trim()
                    next += 1
                    if (candidate.isEmpty() || looksLikeOnlyLabel(candidate) || isTableHeader(candidate)) {
                        continue
                    }
                    if (reject?.invoke(candidate) == true) {
                        continue
                    }
                    val cleaned = cleanExtracted(candidate)
                    if (cleaned.isNotEmpty()) {
                        return cleaned
                    }
                }
            }
        }
        return ""
    }

    fun findDateNearLabels(lines: List<String>, labels: List<String>, maxNextLines: Int = 2): DateRange {
        val normalizedLabels = labels.map { normalizeLine(it) }.filter { it.isNotEmpty() }
        for (index in lines.indices) {
            val raw = lines[index]
            if (normalizedLabels.none { hasLabel(raw, it) }) {
                continue
            }
            parseDateRange(raw).takeIf { it.start.isNotEmpty() }?.let { return it }
            var next = index + 1
            var used = 0
            while (next < lines.size && used < maxNextLines) {
                val range = parseDateRange(lines[next])
                next += 1
                used += 1
                if (range.start.isNotEmpty()) {
                    return range
                }
            }
        }
        return DateRange()
    }

    private fun looksLikeAmount(value: String): Boolean {
        if (!Regex("\\d").containsMatchIn(value) || value.length > 100) {
            return false
        }
        if (Regex("\\d{1,2}:\\d{2}").containsMatchIn(value)) {
            return false
        }
        if (Regex("\\b(VIGENCIA|HRS|HORAS|DESDE|HASTA|PAGINA)\\b").containsMatchIn(normalizeLine(value))) {
            return false
        }
        return !Regex("^\\d{1,2}[/.-]\\d{1,2}[/.-]\\d{2,4}$").matches(value.trim())
    }

    private val amountPattern = Regex(
        "(?:[${'$'}€]\\s*)?\\d{1,3}(?:[.,\\s]\\d{3})+(?:[.,]\\d{1,2})?(?:\\s*%|\\s*(?:M\\.?\\s*N\\.?|MXN|USD|EUR|EUROS|DLS))?|" +
            "(?:[${'$'}€]\\s*)?\\d+[.,]\\d{1,2}(?:\\s*%|\\s*(?:M\\.?\\s*N\\.?|MXN|USD|EUR|EUROS|DLS))?",
        RegexOption.IGNORE_CASE,
    )

    fun extractAmountToken(value: String?): String {
        val match = amountPattern.find(value ?: "") ?: return ""
        return clean(match.value)
    }

    fun findAmountNearLabels(lines: List<String>, labels: List<String>, maxNextLines: Int = 2): String {
        val normalizedLabels = labels.map { normalizeLine(it) }.filter { it.isNotEmpty() }
        for (index in lines.indices) {
            val raw = lines[index]
            if (isTableHeader(raw)) {
                continue
            }
            for (label in normalizedLabels) {
                val match = findLabelMatch(raw, label) ?: continue
                if (raw.getOrNull(match.start - 1) == '(') {
                    continue
                }
                val previousWord = normalizeLine(
                    Regex("([A-Za-zÁÉÍÓÚÜÑáéíóúüñ]+)\\s*$")
                        .find(raw.substring(0, match.start))
                        ?.groupValues
                        ?.getOrNull(1)
                        .orEmpty(),
                )
                if (Regex("^(DE|DEL|LA|EL|LOS|LAS|AL|A|EN|POR|PARA|SOBRE|CON|SIN|UNA|UN|ESTE|ESTA|ESTOS|ESTAS|SU|SUS)$")
                        .matches(previousWord)
                ) {
                    continue
                }
                val sameLine = valueAfterLabel(raw, label, allowWhitespace = true)
                if (sameLine.isNotEmpty() && looksLikeAmount(sameLine)) {
                    val token = extractAmountToken(sameLine)
                    if (token.isNotEmpty()) {
                        return token
                    }
                }
                var next = index + 1
                var used = 0
                while (next < lines.size && used < maxNextLines) {
                    val candidate = lines[next].trim()
                    next += 1
                    used += 1
                    if (looksLikeAmount(candidate) && !isTableHeader(candidate)) {
                        val token = extractAmountToken(candidate)
                        if (token.isNotEmpty()) {
                            return token
                        }
                    }
                }
            }
        }
        return ""
    }

    fun findPhoneNearLabels(
        lines: List<String>,
        labels: List<String>,
        prefer800: Boolean = false,
        window: Int = 3,
    ): String {
        val normalizedLabels = labels.map { normalizeLine(it) }.filter { it.isNotEmpty() }
        val columnPhones = mutableListOf<String>()
        val fullPhones = mutableListOf<String>()
        for (index in lines.indices) {
            val raw = lines[index]
            var match: LabelMatch? = null
            for (label in normalizedLabels) {
                val found = findLabelMatch(raw, label) ?: continue
                if (match == null || found.start < match.start) {
                    match = found
                }
            }
            if (match == null) {
                continue
            }
            if (match.end >= raw.replace(Regex("\\s+$"), "").length) {
                continue
            }
            if (!raw.contains(':') && raw.length > 80) {
                continue
            }
            val beforeLabel = raw.substring(0, match.start)
            val previousGap = doubleSpaceBeforeTextRegex.findAll(beforeLabel).lastOrNull()
            val columnStart = if (previousGap != null) previousGap.range.last + 1 else 0
            val afterLabel = raw.substring(match.end)
            val gap = doubleSpaceBeforeTextRegex.find(afterLabel)
            val nextColumnStart = if (gap != null) {
                match.end + gap.range.last + 1
            } else {
                raw.length
            }
            for (offset in 0..window) {
                val line = lines.getOrNull(index + offset) ?: continue
                if (offset == 0) {
                    val phones = phonesIn(line)
                    columnPhones.addAll(phones)
                    fullPhones.addAll(phones)
                } else {
                    val start = columnStart.coerceIn(0, line.length)
                    val end = nextColumnStart.coerceIn(0, line.length)
                    if (start < end) {
                        columnPhones.addAll(phonesIn(line.substring(start, end)))
                    }
                    fullPhones.addAll(phonesIn(line))
                }
            }
        }
        fun preferred(phones: List<String>): String? =
            phones.firstOrNull {
                val digits = digitsOnly(it)
                digits.startsWith("800") || digits.startsWith("01800") || digits.startsWith("001800")
            }

        return if (prefer800) {
            preferred(columnPhones)
                ?: preferred(fullPhones)
                ?: columnPhones.firstOrNull()
                ?: fullPhones.firstOrNull()
                ?: ""
        } else {
            columnPhones.firstOrNull() ?: fullPhones.firstOrNull() ?: ""
        }
    }

    fun confidenceFor(values: List<String?>): Float {
        val filled = values.count { !it.isNullOrBlank() }
        if (filled == 0) {
            return 0f
        }
        return min(0.92f, 0.18f + filled * 0.055f)
    }
}
