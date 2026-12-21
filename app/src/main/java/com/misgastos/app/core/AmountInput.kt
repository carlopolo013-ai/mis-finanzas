package com.misgastos.app.core

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Lógica del teclado numérico propio y de "Pegar".
 * El monto se guarda como lo escribe la persona: dígitos y, como mucho, una coma
 * con hasta dos decimales ("1234,5"). Así la pantalla muestra exactamente lo tecleado.
 */
object AmountInput {
    const val MAX_INT_DIGITS = 7

    /** Aplica una tecla: '0'..'9' o ','. Si la tecla no cabe, devuelve el texto igual. */
    fun press(current: String, key: Char): String {
        val comma = current.indexOf(',')
        return when {
            key == ',' -> if (comma >= 0) current else (current.ifEmpty { "0" }) + ","
            key.isDigit() -> when {
                comma >= 0 && current.length - comma - 1 >= 2 -> current
                comma < 0 && current.length >= MAX_INT_DIGITS -> current
                current == "0" -> key.toString()
                else -> current + key
            }
            else -> current
        }
    }

    fun backspace(current: String): String = current.dropLast(1)

    /** "45,9" → 4590 centavos; vacío → 0. */
    fun toCents(s: String): Long {
        if (s.isEmpty()) return 0
        val parts = s.split(',')
        val reais = parts[0].ifEmpty { "0" }.toLongOrNull() ?: return 0
        val dec = parts.getOrNull(1).orEmpty().padEnd(2, '0').take(2).toLongOrNull() ?: 0
        return reais * 100 + dec
    }

    /** 4590 → "45,90"; 4500 → "45". Para cargar un monto ya conocido en el teclado. */
    fun fromCents(cents: Long): String {
        if (cents <= 0) return ""
        val r = cents / 100
        val d = cents % 100
        return if (d == 0L) r.toString() else "$r," + d.toString().padStart(2, '0')
    }

    /** Lo que se ve en grande: "1234,5" → "1.234,5"; vacío → "0". */
    fun display(s: String): String {
        val parts = s.split(',')
        val int = parts[0].trimStart('0').ifEmpty { "0" }
        val grouped = int.reversed().chunked(3).joinToString(".").reversed()
        return if (parts.size > 1) "$grouped,${parts[1]}" else grouped
    }

    private val NUMBER = Regex("""\d[\d.,]*\d|\d""")
    private val AFTER_CURRENCY = Regex("""R\$\s*(\d[\d.,]*\d|\d)""")

    /**
     * Saca el monto de un texto copiado: "R$ 1.234,56", "1234.56", "-45", "Total: R$ 89,90".
     * Si hay "R$", usa el número que le sigue; si no, el primero que encuentre.
     * Con punto y coma, el último separador es el decimal. Con un solo separador, es decimal
     * si le siguen 1 o 2 dígitos ("45,9", "45.90"); si le siguen 3, separa miles ("1.500").
     */
    fun parsePasted(text: String): Long? {
        val token = AFTER_CURRENCY.find(text)?.groupValues?.get(1) ?: NUMBER.find(text)?.value ?: return null
        val lastDot = token.lastIndexOf('.')
        val lastComma = token.lastIndexOf(',')
        val normalized = when {
            lastDot >= 0 && lastComma >= 0 -> {
                val decIdx = maxOf(lastDot, lastComma)
                token.substring(0, decIdx).filter { it.isDigit() } + "." + token.substring(decIdx + 1)
            }
            lastDot >= 0 || lastComma >= 0 -> {
                val sep = if (lastDot >= 0) '.' else ','
                val count = token.count { it == sep }
                val after = token.length - token.lastIndexOf(sep) - 1
                if (count == 1 && after in 1..2) token.replace(sep, '.') else token.filter { it.isDigit() }
            }
            else -> token
        }
        val value = normalized.toBigDecimalOrNull() ?: return null
        val cents = value.setScale(2, RoundingMode.HALF_UP).movePointRight(2)
        if (cents.signum() <= 0) return null
        if (cents >= BigDecimal.TEN.pow(MAX_INT_DIGITS + 2)) return null
        return cents.toLong()
    }
}
