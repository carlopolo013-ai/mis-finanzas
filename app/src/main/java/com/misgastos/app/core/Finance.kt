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
            .filter { it.isExpense && YearMonth.from(it.date).isBefore(current) }
            .groupBy { YearMonth.from(it.date) }
            .mapValues { (_, l) -> l.sumOf { it.cents } }
        if (perMonth.isEmpty()) return null
        val avg = perMonth.values.sum() / perMonth.size
        return ((avg + 50) / 100 * 100) to perMonth.size
    }
}

/** Tarjeta de crédito y movimientos mensuales. */
object Card {
    /**
     * Lo que falta pagar de la tarjeta: compras con crédito menos pagos de factura, de todas las fechas.
     * Nunca negativo (una factura con compras anteriores a la app no deja saldo a favor).
     */
    fun pending(movs: List<Movement>): Long {
        val bought = movs.filter { it.isExpense && it.medio.isCredit }.sumOf { it.cents }
        val paid = movs.filter { it.type == MovType.OUT && it.category == Category.PAGO_TARJETA }.sumOf { it.cents }
        return (bought - paid).coerceAtLeast(0L)
    }

    fun usesCredit(movs: List<Movement>): Boolean =
        movs.any { (it.isExpense && it.medio.isCredit) || it.category == Category.PAGO_TARJETA }
}

object Recurrence {
    /** Meses que toca anotar de [r] hasta [today] inclusive (como máximo [max] de una vez). */
    fun dueMonths(r: Recurring, today: LocalDate, max: Int = 12): List<YearMonth> {
        val current = YearMonth.from(today)
        var m = r.lastApplied?.plusMonths(1) ?: r.startMonth
        val out = mutableListOf<YearMonth>()
        while (!m.isAfter(current) && out.size < max) {
            if (!r.dueDate(m).isAfter(today)) out += m
            m = m.plusMonths(1)
        }
        return out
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
                m.medioLabel,
                m.note,
            ).joinToString(";") { q(it) }
        }
        return "\uFEFF" + (listOf("fecha;tipo;monto;categoria;medio;nota") + rows).joinToString("\n")
    }
}

/** Suscripciones: movimientos mensuales de la categoría Suscripciones (normalmente en la tarjeta de crédito). */
object Subs {
    fun of(rec: List<Recurring>): List<Recurring> =
        rec.filter { it.type == MovType.OUT && it.category == Category.SUSCRIPCIONES }

    fun monthly(subs: List<Recurring>): Long = subs.sumOf { it.cents }

    /** Ordenadas por el próximo cobro (hoy primero). */
    fun byNextCharge(subs: List<Recurring>, today: LocalDate): List<Recurring> =
        subs.sortedWith(compareBy<Recurring> { Finance.daysUntil(it.day, today) ?: 99 }.thenBy { it.title.lowercase() })

    /**
     * Una suscripción nueva cobrada el día [day]. Si ese día ya pasó este mes, [chargedThisMonth]
     * dice si anotar ya el cobro de este mes (true) o empezar el mes que viene (false).
     */
    fun create(
        id: String,
        name: String,
        cents: Long,
        day: Int,
        medio: Medio,
        today: LocalDate,
        chargedThisMonth: Boolean,
    ): Recurring {
        val month = YearMonth.from(today)
        val passed = minOf(day, month.lengthOfMonth()) <= today.dayOfMonth
        return Recurring(
            id = id,
            type = MovType.OUT,
            cents = cents,
            category = Category.SUSCRIPCIONES,
            note = name.trim(),
            medio = medio,
            day = day.coerceIn(1, 31),
            startMonth = month,
            lastApplied = if (passed && !chargedThisMonth) month else null,
        )
    }
}
