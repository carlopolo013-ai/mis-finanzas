package com.misgastos.app.core

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

data class ProjRow(val month: YearMonth, val result: Long, val accumulated: Long)

/** Cuentas de deudas y proyección. Todo en centavos. */
object Finance {

    /** Días hasta el próximo vencimiento (0 = hoy), o null si la deuda no tiene día. */
    fun daysUntil(day: Int, today: LocalDate): Int? {
        if (day <= 0) return null
        fun at(ym: YearMonth): LocalDate = ym.atDay(minOf(day, ym.lengthOfMonth()))
        var due = at(YearMonth.from(today))
        if (due.isBefore(today)) due = at(YearMonth.from(today).plusMonths(1))
        return ChronoUnit.DAYS.between(today, due).toInt()
    }

    /** Resultado mensual (entra - gasta) y ahorro acumulado de [from] y los 11 meses siguientes. */
    fun project(p: ProjParams, from: YearMonth): List<ProjRow> {
        var acc = p.start
        return (0 until 12).map { i ->
            val m = from.plusMonths(i.toLong())
            val until = p.benefitUntil
            val income = p.income + if (until != null && !m.isAfter(until)) p.benefit else 0L
            val result = income - p.spend
            acc += result
            ProjRow(m, result, acc)
        }
    }

    /**
     * Gasto mensual promedio de los meses anteriores a [current] que tienen salidas,
     * redondeado a reales enteros, y cuántos meses se usaron. Null si no hay ninguno.
     */
    fun realMonthlyAverage(movs: List<Movement>, current: YearMonth): Pair<Long, Int>? {
        val perMonth = movs
            .filter { it.type == MovType.OUT && YearMonth.from(it.date).isBefore(current) }
            .groupBy { YearMonth.from(it.date) }
            .mapValues { (_, l) -> l.sumOf { it.cents } }
        if (perMonth.isEmpty()) return null
        val avg = perMonth.values.sum() / perMonth.size
        return ((avg + 50) / 100 * 100) to perMonth.size
    }
}

/** Exportación de todos los movimientos a CSV (punto y coma, coma decimal) para Excel / Planilhas en portugués. */
object Csv {
    fun build(list: List<Movement>): String {
        fun q(s: String) = if (s.any { it == ';' || it == '"' || it == '\n' || it == '\r' }) "\"" + s.replace("\"", "\"\"") + "\"" else s
        val rows = list.sortedWith(compareBy<Movement> { it.date }.thenBy { it.ts }).map { m ->
            listOf(
                m.date.toString(),
                if (m.type == MovType.IN) "Entró" else "Salió",
                Money.forInput(m.cents),
                m.category.label,
                m.medio.label,
                m.note,
            ).joinToString(";") { q(it) }
        }
        return "\uFEFF" + (listOf("fecha;tipo;monto;categoria;medio;nota") + rows).joinToString("\n")
    }
}
