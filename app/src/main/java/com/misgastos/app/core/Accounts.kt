package com.misgastos.app.core

import java.time.LocalDate
import java.time.YearMonth

/** Saldos de cada cuenta: efectivo y las cuentas del banco. La tarjeta de crédito no es una cuenta: es lo que debes. */
object Accounts {
    val ALL: List<Medio> = Medio.entries.filter { !it.isCredit }

    /**
     * Saldo de [medio]: el saldo real anotado ([base]) más las entradas y menos las salidas
     * anotadas después. Sin saldo anotado, parte de cero y suma todo lo anotado.
     */
    fun balance(medio: Medio, movs: List<Movement>, base: BalanceBase?): Long {
        val after = movs.filter { it.medio == medio && (base == null || it.ts > base.ts) }
        return (base?.cents ?: 0L) + after.sumOf { if (it.type == MovType.IN) it.cents else -it.cents }
    }

    fun all(movs: List<Movement>, bases: Map<String, BalanceBase>): Map<Medio, Long> =
        ALL.associateWith { balance(it, movs, bases[it.key]) }

    /** Los dos movimientos de pasar [cents] de [from] a [to] (sacar efectivo, depositar). Comparten el id base. */
    fun transfer(from: Medio, to: Medio, cents: Long, date: LocalDate, now: Long, baseId: String): List<Movement> {
        val note = "${from.label} → ${to.label}"
        return listOf(
            Movement("$TRANSFER_PREFIX$baseId-out", MovType.OUT, cents, Category.MOVER_SALE, date, note, now, from),
            Movement("$TRANSFER_PREFIX$baseId-in", MovType.IN, cents, Category.MOVER_ENTRA, date, note, now, to),
        )
    }

    /** Ids de los dos lados del paso entre cuentas al que pertenece [m]. */
    fun transferPair(m: Movement): List<String> {
        val base = m.id.removeSuffix("-out").removeSuffix("-in")
        return listOf("$base-out", "$base-in")
    }

    const val TRANSFER_PREFIX = "tr-"
}

/** Lo que te falta ganar este mes para cubrir tus cuentas, repartido en los días de trabajo que quedan. */
data class DailyGoal(
    /** Lo que necesitas en el mes (gasto mensual previsto). */
    val need: Long,
    /** Lo mismo más el % extra. */
    val needExtra: Long,
    /** Ingresos ya anotados este mes. */
    val earned: Long,
    /** Seguro de desempleo de este mes que todavía no anotaste. */
    val expected: Long,
    val remaining: Long,
    val remainingExtra: Long,
    /** Días de trabajo de hoy a fin de mes (hoy incluido). */
    val daysLeft: Int,
    val perDay: Long,
    val perDayExtra: Long,
    /** Meta fija del mes: [need] entre todos los días de trabajo del mes. */
    val monthPerDay: Long,
    val monthPerDayExtra: Long,
)

object Goals {
    /** Días de trabajo (de lunes a lunes + [workDays] - 1) entre [from] y [to], ambos incluidos. */
    fun workDaysBetween(from: LocalDate, to: LocalDate, workDays: Int): Int {
        val wd = workDays.coerceIn(1, 7)
        var d = from
        var n = 0
        while (!d.isAfter(to)) {
            if (d.dayOfWeek.value <= wd) n++
            d = d.plusDays(1)
        }
        return n
    }

    private fun ceilDiv(a: Long, b: Int): Long = if (b <= 0) a else (a + b - 1) / b

    fun daily(movs: List<Movement>, p: ProjParams, g: GoalParams, today: LocalDate): DailyGoal {
        val month = YearMonth.from(today)
        val ofMonth = movs.filter { YearMonth.from(it.date) == month }
        val earned = Totals.income(ofMonth)
        val until = p.benefitUntil
        val benefitThisMonth = until != null && !month.isAfter(until)
        val benefitLogged = ofMonth.any { it.isIncome && it.category == Category.SEGURO }
        val expected = if (benefitThisMonth && !benefitLogged) p.benefit else 0L
        val need = p.spend
        val needExtra = need + need * g.extraPct.coerceIn(0, 200) / 100
        val remaining = (need - earned - expected).coerceAtLeast(0L)
        val remainingExtra = (needExtra - earned - expected).coerceAtLeast(0L)
        val daysLeft = workDaysBetween(today, month.atEndOfMonth(), g.workDays)
        val monthDays = workDaysBetween(month.atDay(1), month.atEndOfMonth(), g.workDays)
        val fixed = if (benefitThisMonth) p.benefit else 0L
        return DailyGoal(
            need = need,
            needExtra = needExtra,
            earned = earned,
            expected = expected,
            remaining = remaining,
            remainingExtra = remainingExtra,
            daysLeft = daysLeft,
            perDay = ceilDiv(remaining, daysLeft),
            perDayExtra = ceilDiv(remainingExtra, daysLeft),
            monthPerDay = ceilDiv((need - fixed).coerceAtLeast(0L), monthDays),
            monthPerDayExtra = ceilDiv((needExtra - fixed).coerceAtLeast(0L), monthDays),
        )
    }
}
