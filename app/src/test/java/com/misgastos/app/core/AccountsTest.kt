package com.misgastos.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AccountsTest {
    private val today = LocalDate.of(2026, 12, 21) // lunes

    private fun mov(id: String, t: MovType, c: Long, k: Category, m: Medio, ts: Long, d: LocalDate = today) =
        Movement(id, t, c, k, d, "", ts, m)

    @Test fun saldosPorCuenta() {
        val movs = listOf(
            mov("1", MovType.IN, 100_000, Category.TRABAJO, Medio.NUBANK, 10),
            mov("2", MovType.OUT, 20_000, Category.SUPERMERCADO, Medio.NUBANK, 20),
            mov("3", MovType.OUT, 5_000, Category.TRANSPORTE, Medio.EFECTIVO, 30),
            mov("4", MovType.OUT, 9_000, Category.COMPRAS, Medio.NUBANK_CREDITO, 40), // tarjeta: no toca la cuenta
            mov("5", MovType.OUT, 9_000, Category.PAGO_TARJETA, Medio.NUBANK, 50),    // pagar la factura sí
        )
        val b = Accounts.all(movs, emptyMap())
        assertEquals(71_000L, b[Medio.NUBANK])
        assertEquals(-5_000L, b[Medio.EFECTIVO])
        assertEquals(0L, b[Medio.PAGBANK])
        assertTrue(Medio.NUBANK_CREDITO !in b)
        // Saldo real anotado en ts=25: cuenta solo lo posterior
        assertEquals(50_000L - 9_000L, Accounts.balance(Medio.NUBANK, movs, BalanceBase(50_000, 25)))
    }

    @Test fun pasarEntreCuentasNoEsGastoNiIngreso() {
        val tr = Accounts.transfer(Medio.NUBANK, Medio.EFECTIVO, 30_000, today, 100, "x")
        assertEquals(0L, Totals.income(tr))
        assertEquals(0L, Totals.expense(tr))
        val b = Accounts.all(tr, emptyMap())
        assertEquals(-30_000L, b[Medio.NUBANK])
        assertEquals(30_000L, b[Medio.EFECTIVO])
        assertEquals(listOf("tr-x-out", "tr-x-in"), Accounts.transferPair(tr[1]))
        assertTrue(Category.forType(MovType.OUT).none { it.isTransfer })
    }

    @Test fun diasDeTrabajo() {
        // 21 al 31 de diciembre de 2026: lun 21 ... jue 31; domingo 27 libre con 6 días
        assertEquals(10, Goals.workDaysBetween(today, LocalDate.of(2026, 12, 31), 6))
        assertEquals(11, Goals.workDaysBetween(today, LocalDate.of(2026, 12, 31), 7))
        assertEquals(9, Goals.workDaysBetween(today, LocalDate.of(2026, 12, 31), 5))
    }

    @Test fun metaDiaria() {
        val p = ProjParams(income = 0, benefit = 196_600, benefitUntil = java.time.YearMonth.of(2027, 3), spend = 533_000)
        val g = GoalParams(workDays = 6, extraPct = 20)
        val movs = listOf(mov("1", MovType.IN, 100_000, Category.TRABAJO, Medio.NUBANK, 1, LocalDate.of(2026, 12, 5)))
        val d = Goals.daily(movs, p, g, today)
        assertEquals(196_600L, d.expected)                 // seguro de diciembre sin anotar
        assertEquals(533_000L - 100_000 - 196_600, d.remaining) // 236.400
        assertEquals(10, d.daysLeft)
        assertEquals(23_640L, d.perDay)
        assertEquals(639_600L, d.needExtra)
        assertEquals((639_600L - 296_600 + 9) / 10, d.perDayExtra)
        // Con el seguro ya anotado no se descuenta dos veces
        val conSeguro = movs + mov("2", MovType.IN, 196_600, Category.SEGURO, Medio.NUBANK, 2, LocalDate.of(2026, 12, 10))
        val d2 = Goals.daily(conSeguro, p, g, today)
        assertEquals(0L, d2.expected)
        assertEquals(d.remaining, d2.remaining)
        // Un paso entre cuentas no cuenta como ganado
        val conPaso = movs + Accounts.transfer(Medio.EFECTIVO, Medio.NUBANK, 50_000, today, 3, "y")
        assertEquals(d.remaining, Goals.daily(conPaso, p, g, today).remaining)
    }
}
