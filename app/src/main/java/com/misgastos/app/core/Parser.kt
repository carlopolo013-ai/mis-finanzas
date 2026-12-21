package com.misgastos.app.core

import java.text.Normalizer
import java.time.LocalDate

data class ParsedEntry(
    val type: MovType,
    val cents: Long,
    val category: Category,
    val date: LocalDate,
    val note: String,
    val medio: Medio,
    val pix: Boolean = false,
)

sealed interface ParseResult {
    data class Ok(val entry: ParsedEntry) : ParseResult

    /** No hay ningún número en la línea. */
    data object NoAmount : ParseResult

    /** Hay un número, pero sin "-" ni "+" delante. */
    data object NeedSign : ParseResult
}

/**
 * Lee una línea de registro rápido:
 *
 *     -45 supermercado         salida de R$ 45
 *     +100 sueldo              entrada de R$ 100
 *     18/12 -1.234,50 alquiler con fecha (sin fecha = hoy)
 *     -45 supermercado nubank  con medio de pago (sin medio = [defaultMedio])
 *     -80 farmacia credito     con Nubank crédito
 *
 * El signo es obligatorio: "-" salida, "+" entrada. La categoría se deduce del nombre.
 */
object Parser {
    private val AMOUNT = Regex("^[+-](r\\$)?\\d[\\d.,]*$", RegexOption.IGNORE_CASE)
    private val UNSIGNED_NUMBER = Regex("^(r\\$)?\\d[\\d.,]*$", RegexOption.IGNORE_CASE)
    private val DATE = Regex("^(\\d{1,2})[/.-](\\d{1,2})(?:[/.-](\\d{2,4}))?$")
    private val DIACRITICS = Regex("\\p{InCombiningDiacriticalMarks}+")
    private const val MAX_NOTE = 120
    private val MEDIO = Regex("^(nubank|nu|debito|credito|cred|credit|pagbank|pagseguro|pag|efectivo|efetivo|dinheiro|cash|especie)$")
    private val CREDIT = Regex("^(credito|cred|credit)$")

    private fun rules(vararg pairs: Pair<Category, String>): List<Pair<Category, Regex>> =
        pairs.map { (cat, words) -> cat to Regex("(^|[^a-z0-9])($words)([^a-z0-9]|$)") }

    // El orden importa: gana la primera categoría que coincide.
    private val OUT_RULES = rules(
        Category.PAGO_TARJETA to "fatura|factura|cartao|tarjeta",
        Category.COMPRAS to "mercado livre|mercadolivre|shopee|amazon|aliexpress|shein|magalu|online|temu",
        Category.SUSCRIPCIONES to "netflix|spotify|youtube|disney|prime video|hbo|icloud|google one|claude|assinatura|suscripcion",
        Category.DEUDAS to "cuota|parcela|deuda|divida|emprestimo|prestamo",
        Category.ALQUILER to "alquiler|aluguel|renta",
        Category.SERVICIOS to "luz|agua|internet|gas|telefone|telefono|energia|electricidad|celular",
        Category.SALUD to "farmacia|remedio|medico|salud|saude|dentista|consulta|drogaria",
        Category.EDUCACION to "escuela|escola|colegio|creche|guarderia|educacion|educacao|material",
        Category.TRANSPORTE to "uber|99|onibus|bus|colectivo|metro|subte|tren|gasolina|combustivel|nafta|taxi|transporte|pedagio|peaje",
        Category.SUPERMERCADO to "mercado|super|supermercado|feira|padaria|panaderia|comida|acougue|hortifruti|atacadao",
    )

    private val IN_RULES = rules(
        Category.TRABAJO to "oliveiras|trabajo|trabalho|diaria|sueldo|salario|pizzaria",
        Category.SEGURO to "seguro|desemprego|desempleo",
    )

    fun normalize(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD).replace(DIACRITICS, "").lowercase()

    fun categorize(note: String, type: MovType): Category {
        val n = normalize(note)
        val rules = if (type == MovType.IN) IN_RULES else OUT_RULES
        return rules.firstOrNull { (_, re) -> re.containsMatchIn(n) }?.first ?: Category.default(type)
    }

    fun parseLine(line: String, today: LocalDate, defaultMedio: Medio = Medio.EFECTIVO): ParseResult {
        val tokens = line.replace('\u2212', '-').trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.toMutableList()
        if (tokens.isEmpty()) return ParseResult.NoAmount

        var date = today
        if (tokens.size > 1) {
            parseDate(tokens[0], today)?.let { date = it; tokens.removeAt(0) }
        }

        val idx = tokens.indexOfFirst { AMOUNT.matches(it) }
        if (idx < 0) {
            return if (tokens.any { UNSIGNED_NUMBER.matches(it) }) ParseResult.NeedSign else ParseResult.NoAmount
        }
        val raw = tokens.removeAt(idx)
        val type = if (raw.startsWith("+")) MovType.IN else MovType.OUT
        val cents = Money.parse(raw.substring(1)) ?: return ParseResult.NoAmount
        if (cents <= 0L) return ParseResult.NoAmount

        // Medio de pago: "nubank"/"debito" = Nubank débito, "credito" = Nubank crédito ("nubank credito" también).
        var medio = defaultMedio
        val words = tokens.map { normalize(it) }.filter { MEDIO.matches(it) }
        if (words.isNotEmpty()) {
            tokens.removeAll { MEDIO.matches(normalize(it)) }
            val w = words.first()
            medio = when {
                words.any { CREDIT.matches(it) } -> Medio.NUBANK_CREDITO
                w.startsWith("nu") || w == "debito" -> Medio.NUBANK
                w.startsWith("pag") -> Medio.PAGBANK
                else -> Medio.EFECTIVO
            }
        }

        // "pix": se marca como Pix y sale del nombre; el efectivo no hace Pix.
        val pix = tokens.any { normalize(it) == "pix" }
        if (pix) {
            tokens.removeAll { normalize(it) == "pix" }
            medio = Pix.medioFor(medio)
        }

        val note = tokens.joinToString(" ").take(MAX_NOTE)
        return ParseResult.Ok(ParsedEntry(type, cents, categorize(note, type), date, note, medio, pix))
    }

    private fun parseDate(token: String, today: LocalDate): LocalDate? {
        val m = DATE.matchEntire(token) ?: return null
        val day = m.groupValues[1].toInt()
        val month = m.groupValues[2].toInt()
        val yearGiven = m.groupValues[3]
        var year = if (yearGiven.isEmpty()) today.year else yearGiven.toInt()
        if (yearGiven.isNotEmpty() && year < 100) year += 2000
        var d = runCatching { LocalDate.of(year, month, day) }.getOrNull() ?: return null
        // "30/12" escrito en enero es del año pasado.
        if (yearGiven.isEmpty() && d.isAfter(today.plusDays(1))) {
            d = runCatching { LocalDate.of(year - 1, month, day) }.getOrNull() ?: return null
        }
        return d
    }
}
