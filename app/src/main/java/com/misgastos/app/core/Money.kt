package com.misgastos.app.core

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth

/** Formato y lectura de reales (R$). Todo en centavos para evitar errores de coma flotante. */
object Money {
    private val LEADING_CURRENCY = Regex("^R\\$\\s*", RegexOption.IGNORE_CASE)
    private val WHITESPACE = Regex("\\s")
    private val DECIMAL_COMMA = Regex(",\\d{1,2}$")
    private val THOUSANDS_DOT = Regex("\\.\\d{3}$")
    private const val MAX_CENTS = 100_000_000_000_00L // R$ 100.000.000.000

    /** "R$ 1.234,56"; sin decimales si es un monto entero; negativo como "-R$ 45". */
    fun format(cents: Long): String {
        val abs = kotlin.math.abs(cents)
        val units = groupThousands(abs / 100)
        val frac = abs % 100
        val body = if (frac == 0L) units else "$units,${frac.toString().padStart(2, '0')}"
        return (if (cents < 0) "-" else "") + "R$ $body"
    }

    /** Monto para mostrar en un campo de edición: "45,5" -> "45,50". */
    fun forInput(cents: Long): String {
        val abs = kotlin.math.abs(cents)
        val frac = abs % 100
        return if (frac == 0L) (abs / 100).toString() else "${abs / 100},${frac.toString().padStart(2, '0')}"
    }

    /**
     * Lee un monto escrito a mano y devuelve centavos (>= 0), o null si no es un número.
     * Acepta "45", "45,5", "45.50", "1.234,56", "1,234.56", "R$ 45".
     */
    fun parse(raw: String): Long? {
        var s = raw.trim().replace(LEADING_CURRENCY, "").replace(WHITESPACE, "")
        s = when {
            DECIMAL_COMMA.containsMatchIn(s) -> s.replace(".", "").replace(',', '.')
            THOUSANDS_DOT.containsMatchIn(s) && !s.contains(',') -> s.replace(".", "")
            else -> s.replace(",", "")
        }
        val value: BigDecimal = s.toBigDecimalOrNull() ?: return null
        if (value.signum() < 0) return null
        val cents = value.setScale(2, RoundingMode.HALF_UP).movePointRight(2)
        if (cents > BigDecimal.valueOf(MAX_CENTS)) return null
        return cents.toLong()
    }

    private fun groupThousands(n: Long): String {
        val s = n.toString()
        val sb = StringBuilder()
        s.forEachIndexed { i, c ->
            if (i > 0 && (s.length - i) % 3 == 0) sb.append('.')
            sb.append(c)
        }
        return sb.toString()
    }
}

/** Nombres de meses y días en castellano (fijos, para no depender del idioma del teléfono). */
object Fechas {
    private val MESES = listOf(
        "enero", "febrero", "marzo", "abril", "mayo", "junio",
        "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre",
    )
    private val DIAS = listOf("lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo")

    fun mes(month: Int): String = MESES[month - 1]

    fun mesCapitalizado(month: Int): String = mes(month).replaceFirstChar { it.uppercase() }

    /** "viernes 18 de diciembre" */
    fun diaLargo(d: LocalDate): String = "${DIAS[d.dayOfWeek.value - 1]} ${d.dayOfMonth} de ${mes(d.monthValue)}"

    /** "18/12/2026" */
    fun corta(d: LocalDate): String =
        "%02d/%02d/%04d".format(d.dayOfMonth, d.monthValue, d.year)

    /** "18/12" */
    fun diaMes(d: LocalDate): String = "%02d/%02d".format(d.dayOfMonth, d.monthValue)

    /** "dic 26" */
    fun mesCorto(m: YearMonth): String = "${mes(m.monthValue).take(3)} ${(m.year % 100).toString().padStart(2, '0')}"

    /** Lee "2027-03" o "03/2027". */
    fun parseMonth(raw: String): YearMonth? {
        val s = raw.trim()
        Regex("^(\\d{4})-(\\d{1,2})$").matchEntire(s)?.let {
            return runCatching { YearMonth.of(it.groupValues[1].toInt(), it.groupValues[2].toInt()) }.getOrNull()
        }
        Regex("^(\\d{1,2})/(\\d{4})$").matchEntire(s)?.let {
            return runCatching { YearMonth.of(it.groupValues[2].toInt(), it.groupValues[1].toInt()) }.getOrNull()
        }
        return null
    }

    /** "2027-03" */
    fun monthInput(m: YearMonth): String = "%04d-%02d".format(m.year, m.monthValue)
}
