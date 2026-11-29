package app.mypass

import java.text.Normalizer
import java.time.LocalDate
import java.util.Locale
import kotlin.math.min

object DocumentFields {
    data class DateRange(val start: String = "", val end: String = "")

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

    fun normalize(value: String?): String {
        val decomposed = Normalizer.normalize(value ?: "", Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{Mn}+"), "").uppercase(Locale.US)
    }

    fun normalizeLine(value: String?): String {
        return normalize(value).replace(Regex("[ \\t]+"), " ").trim()
    }

    fun lines(text: String?): List<String> {
        return (text ?: "")
            .replace("\r", "\n")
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
        val text = normalize(value)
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

        add(Regex("\\b(\\d{4})[\\s/.-]+(\\d{1,2})[\\s/.-]+(\\d{1,2})\\b")) { match ->
            isoDate(match.groupValues[1].toInt(), match.groupValues[2].toInt(), match.groupValues[3].toInt())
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
            if (digits.length !in 10..15) {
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
        val text = value ?: ""
        Regex("(?:https?://|www\\.)[^\\s<>\"')]+", RegexOption.IGNORE_CASE).find(text)?.let {
            return it.value.replace(Regex("[.,;]+$"), "")
        }
        val domain = Regex("(?<!@)\\b(?:[a-z0-9-]+\\.)+(?:com\\.mx|com|mx|net|org|gob\\.mx|edu\\.mx)\\b", RegexOption.IGNORE_CASE)
            .find(text)
        return domain?.value?.replace(Regex("[.,;]+$"), "").orEmpty()
    }

    fun currencyFrom(value: String?): String {
        val text = normalize(value)
        return when {
            Regex("\\b(USD|DLS|DOLARES|U\\.S\\.)\\b").containsMatchIn(text) -> "USD"
            Regex("\\bEUR\\b|EUROS").containsMatchIn(text) -> "EUR"
            Regex("\\bMXN\\b|M\\.N\\.|PESOS|MONEDA NACIONAL").containsMatchIn(text) -> "MXN"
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

    private fun valueAfterColon(raw: String): String {
        val index = raw.lastIndexOf(':')
        return if (index == -1 || index == raw.length - 1) "" else cleanExtracted(raw.substring(index + 1))
    }

    private fun valueAfterCells(raw: String, label: String): String {
        val cells = raw.split(Regex("\\s{2,}")).map { it.trim() }.filter { it.isNotEmpty() }
        if (cells.size < 2) {
            return ""
        }
        val normalizedLabel = normalizeLine(label)
        val index = cells.indexOfFirst { normalizeLine(it).contains(normalizedLabel) }
        if (index == -1 || index >= cells.lastIndex) {
            return ""
        }
        return cleanExtracted(cells.drop(index + 1).joinToString(" "))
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

    fun findLabeledValue(
        lines: List<String>,
        labels: List<String>,
        allowNextLine: Boolean = true,
        maxNextLines: Int = 2,
        reject: ((String) -> Boolean)? = null,
    ): String {
        val normalizedLabels = labels.map { normalizeLine(it) }.filter { it.isNotEmpty() }
        for (index in lines.indices) {
            val raw = lines[index]
            val normalized = normalizeLine(raw)
            for (label in normalizedLabels) {
                if (!normalized.contains(label)) {
                    continue
                }
                val sameLine = valueAfterColon(raw).ifEmpty { valueAfterCells(raw, label) }
                if (sameLine.isNotEmpty() && !looksLikeOnlyLabel(sameLine)) {
                    return cleanExtracted(sameLine)
                }
                if (!allowNextLine || isTableHeader(raw)) {
                    continue
                }
                var next = index + 1
                while (next < lines.size && next <= index + maxNextLines) {
                    val candidate = lines[next].trim()
                    next += 1
                    if (candidate.isEmpty() || looksLikeOnlyLabel(candidate) || isTableHeader(candidate)) {
                        continue
                    }
                    if (reject?.invoke(candidate) == true) {
                        continue
                    }
                    return cleanExtracted(candidate)
                }
            }
        }
        return ""
    }

    fun findDateNearLabels(lines: List<String>, labels: List<String>, maxNextLines: Int = 2): DateRange {
        val normalizedLabels = labels.map { normalizeLine(it) }.filter { it.isNotEmpty() }
        for (index in lines.indices) {
            val normalized = normalizeLine(lines[index])
            if (normalizedLabels.none { normalized.contains(it) }) {
                continue
            }
            parseDateRange(lines[index]).takeIf { it.start.isNotEmpty() }?.let { return it }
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
        if (!Regex("\\d").containsMatchIn(value)) {
            return false
        }
        if (Regex("\\d{1,2}:\\d{2}").containsMatchIn(value)) {
            return false
        }
        if (Regex("\\b(VIGENCIA|HRS|HORAS|DESDE|HASTA)\\b").containsMatchIn(normalizeLine(value))) {
            return false
        }
        return !Regex("^\\d{1,2}[/.-]\\d{1,2}[/.-]\\d{2,4}$").matches(value.trim())
    }

    fun findAmountNearLabels(lines: List<String>, labels: List<String>, maxNextLines: Int = 2): String {
        val normalizedLabels = labels.map { normalizeLine(it) }.filter { it.isNotEmpty() }
        for (index in lines.indices) {
            val raw = lines[index]
            val normalized = normalizeLine(raw)
            for (label in normalizedLabels) {
                if (!normalized.contains(label)) {
                    continue
                }
                val sameLine = valueAfterColon(raw).ifEmpty { valueAfterCells(raw, label) }
                if (sameLine.isNotEmpty() && looksLikeAmount(sameLine)) {
                    return cleanExtracted(sameLine)
                }
                if (isTableHeader(raw)) {
                    continue
                }
                var next = index + 1
                var used = 0
                while (next < lines.size && used < maxNextLines) {
                    val candidate = lines[next].trim()
                    next += 1
                    used += 1
                    if (looksLikeAmount(candidate) && !isTableHeader(candidate)) {
                        return cleanExtracted(candidate)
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
        window: Int = 2,
    ): String {
        val normalizedLabels = labels.map { normalizeLine(it) }.filter { it.isNotEmpty() }
        val collected = mutableListOf<String>()
        for (index in lines.indices) {
            val normalized = normalizeLine(lines[index])
            if (normalizedLabels.none { normalized.contains(it) }) {
                continue
            }
            for (offset in 0..window) {
                val line = lines.getOrNull(index + offset) ?: continue
                collected.addAll(phonesIn(line))
            }
        }
        if (collected.isEmpty()) {
            return ""
        }
        return if (prefer800) {
            collected.firstOrNull { digitsOnly(it).startsWith("800") } ?: collected.first()
        } else {
            collected.first()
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
