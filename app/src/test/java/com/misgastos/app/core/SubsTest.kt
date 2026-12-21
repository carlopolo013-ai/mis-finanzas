package com.misgastos.app.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class SubsTest {
    private val today = LocalDate.of(2026, 12, 21)

    @Test fun creaYOrdena() {
        val netflix = Subs.create("n", " Netflix ", 5_590, 25, Medio.NUBANK_CREDITO, today, chargedThisMonth = true)
        assertEquals("Netflix", netflix.note)
        assertEquals(null, netflix.lastApplied) // el 25 aún no llega: se anota solo ese día
        assertEquals(emptyList<YearMonth>(), Recurrence.dueMonths(netflix, today))
        assertEquals(listOf(YearMonth.of(2026, 12)), Recurrence.dueMonths(netflix, LocalDate.of(2026, 12, 25)))

        val spotify = Subs.create("s", "Spotify", 2_190, 5, Medio.NUBANK_CREDITO, today, chargedThisMonth = true)
        assertEquals(listOf(YearMonth.of(2026, 12)), Recurrence.dueMonths(spotify, today)) // ya pasó: se anota ahora
        val noAhora = Subs.create("s2", "Spotify", 2_190, 5, Medio.NUBANK_CREDITO, today, chargedThisMonth = false)
        assertEquals(emptyList<YearMonth>(), Recurrence.dueMonths(noAhora, today))

        val otro = Recurring("x", MovType.OUT, 100, Category.ALQUILER, "", Medio.NUBANK, 1, YearMonth.of(2026, 1), null)
        val subs = Subs.of(listOf(netflix, spotify, otro))
        assertEquals(2, subs.size)
        assertEquals(7_780L, Subs.monthly(subs))
        assertEquals(listOf("n", "s"), Subs.byNextCharge(subs, today).map { it.id }) // 25 en 4 días; 5 en enero
        // El cobro en crédito suma a la tarjeta pendiente
        assertEquals(5_590L, Card.pending(listOf(netflix.toMovement(YearMonth.of(2026, 12), 0))))
    }
}
