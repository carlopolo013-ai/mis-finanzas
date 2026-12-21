package com.misgastos.app.core

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ParserTest {
    private val today = LocalDate.of(2026, 12, 20)

    private fun ok(line: String, now: LocalDate = today): ParsedEntry {
        val r = Parser.parseLine(line, now)
        assertTrue("esperaba Ok para '$line' pero fue $r", r is ParseResult.Ok)
        return (r as ParseResult.Ok).entry
    }

    @Test fun salidaConMenos() {
        val e = ok("-45 supermercado")
        assertEquals(MovType.OUT, e.type)
        assertEquals(4500L, e.cents)
        assertEquals(Category.SUPERMERCADO, e.category)
        assertEquals("supermercado", e.note)
        assertEquals(today, e.date)
    }

    @Test fun entradaConMas() {
        val e = ok("+100 Oliveiras")
        assertEquals(MovType.IN, e.type)
        assertEquals(10000L, e.cents)
        assertEquals(Category.TRABAJO, e.category)
    }

    @Test fun entradaSinPalabraClaveEsOtrosIngresos() {
        assertEquals(Category.OTROS_IN, ok("+50 regalo").category)
    }

    @Test fun montoConMilesYComa() {
        assertEquals(123450L, ok("-1.234,50 alquiler").cents)
        assertEquals(Category.ALQUILER, ok("-1.234,50 alquiler").category)
    }

    @Test fun montoConPuntoDecimal() {
        assertEquals(4550L, ok("-45.50 uber").cents)
        assertEquals(Category.TRANSPORTE, ok("-45.50 uber").category)
    }

    @Test fun conFechaCorta() {
        val e = ok("18/12 -45 uber")
        assertEquals(LocalDate.of(2026, 12, 18), e.date)
        assertEquals("uber", e.note)
    }

    @Test fun fechaSinAnioPosteriorEsDelAnioPasado() {
        assertEquals(LocalDate.of(2025, 12, 30), ok("30/12 -10 pan", LocalDate.of(2026, 1, 5)).date)
    }

    @Test fun fechaInvalidaNoEsFecha() {
        val e = ok("31/02 -10 pan")
        assertEquals(today, e.date)
        assertEquals("31/02 pan", e.note)
    }

    @Test fun simboloRealYMenosUnicode() {
        assertEquals(1250L, ok("-R$12,5 netflix").cents)
        assertEquals(Category.SUSCRIPCIONES, ok("\u221212,5 netflix").category)
    }

    @Test fun elNumeroSinSignoNoEsElMonto() {
        val e = ok("uber 99 -20")
        assertEquals(2000L, e.cents)
        assertEquals("uber 99", e.note)
    }

    @Test fun sinSignoPideSigno() {
        assertEquals(ParseResult.NeedSign, Parser.parseLine("supermercado 45", today))
        assertEquals(ParseResult.NeedSign, Parser.parseLine("45", today))
    }

    @Test fun sinMonto() {
        assertEquals(ParseResult.NoAmount, Parser.parseLine("hola", today))
        assertEquals(ParseResult.NoAmount, Parser.parseLine("", today))
        assertEquals(ParseResult.NoAmount, Parser.parseLine("-0 nada", today))
    }

    @Test fun sinNombreQuedaNotaVacia() {
        val e = ok("-30")
        assertEquals("", e.note)
        assertEquals(Category.OTROS, e.category)
    }

    @Test fun categoriasConAcentosYPalabrasCompletas() {
        assertEquals(Category.SALUD, ok("-20 Farmacia").category)
        assertEquals(Category.EDUCACION, ok("-300 Educación").category)
        // "gas" dentro de otra palabra no cuenta
        assertEquals(Category.OTROS, ok("-20 vegas").category)
        assertEquals(Category.SERVICIOS, ok("-80 gas").category)
    }

    // ---- Money ----

    @Test fun formatoDeReales() {
        assertEquals("R$ 0", Money.format(0))
        assertEquals("R$ 45", Money.format(4500))
        assertEquals("R$ 45,05", Money.format(4505))
        assertEquals("R$ 1.234,56", Money.format(123456))
        assertEquals("R$ 1.234.567", Money.format(123456700))
        assertEquals("-R$ 45", Money.format(-4500))
    }

    @Test fun lecturaDeMontos() {
        assertEquals(4500L, Money.parse("45"))
        assertEquals(4550L, Money.parse("45,5"))
        assertEquals(123456L, Money.parse("1.234,56"))
        assertEquals(123456L, Money.parse("1,234.56"))
        assertEquals(123400L, Money.parse("1.234"))
        assertEquals(4500L, Money.parse("R$ 45"))
        assertNull(Money.parse("abc"))
        assertNull(Money.parse(""))
    }

    @Test fun montoParaEditar() {
        assertEquals("45", Money.forInput(4500))
        assertEquals("45,50", Money.forInput(4550))
    }

    @Test fun totales() {
        fun mv(t: MovType, c: Long) = Movement("x", t, c, Category.default(t), today, "", 0)
        val l = listOf(mv(MovType.IN, 10000), mv(MovType.OUT, 4500), mv(MovType.OUT, 500))
        assertEquals(10000L, Totals.income(l))
        assertEquals(5000L, Totals.expense(l))
        assertEquals(5000L, Totals.balance(l))
    }

    @Test fun fechasEnCastellano() {
        assertEquals("sábado 19 de diciembre", Fechas.diaLargo(LocalDate.of(2026, 12, 19)))
        assertEquals("Diciembre", Fechas.mesCapitalizado(12))
        assertEquals("05/01/2026", Fechas.corta(LocalDate.of(2026, 1, 5)))
    }

    // ---- medio de pago ----

    @Test fun medioDePago() {
        val e = ok("-45 supermercado nubank")
        assertEquals(Medio.NUBANK, e.medio)
        assertEquals("supermercado", e.note)
        assertEquals(Medio.PAGBANK, ok("-10 pagbank uber").medio)
        assertEquals(Medio.EFECTIVO, ok("-10 pan dinheiro").medio)
        assertEquals(Medio.PAGBANK, Parser.parseLine("-10 pan", today, Medio.PAGBANK).let { (it as ParseResult.Ok).entry.medio })
        // "pix" marca Pix, sale del nombre y, como el efectivo no hace Pix, pasa a Nubank débito
        val pix = ok("-10 pix fulano")
        assertTrue(pix.pix)
        assertEquals(Medio.NUBANK, pix.medio)
        assertEquals("fulano", pix.note)
        val pb = ok("-30 pagbank PIX feria")
        assertTrue(pb.pix)
        assertEquals(Medio.PAGBANK, pb.medio)
        assertEquals("feria", pb.note)
        assertTrue(!ok("-10 pan nubank").pix)
    }

    @Test fun pixEnEtiquetaYCsv() {
        val m = Movement("1", MovType.IN, 5000, Category.OTROS_IN, LocalDate.of(2026, 12, 18), "fulano", 1, Medio.NUBANK, pix = true)
        assertEquals("Nubank débito · Pix", m.medioLabel)
        assertTrue(Csv.build(listOf(m)).contains(";Nubank débito · Pix;"))
        assertEquals(Medio.NUBANK, Pix.medioFor(Medio.EFECTIVO))
        assertEquals(Medio.NUBANK_CREDITO, Pix.medioFor(Medio.NUBANK_CREDITO))
        val r = Recurring("r", MovType.OUT, 100, Category.ALQUILER, "", Medio.PAGBANK, 5, java.time.YearMonth.of(2026, 12), null, pix = true)
        assertTrue(r.toMovement(java.time.YearMonth.of(2027, 1), 0).pix)
    }

    // ---- deudas y proyección ----

    @Test fun diasHastaVencimiento() {
        assertEquals(5, Finance.daysUntil(25, today))
        assertEquals(0, Finance.daysUntil(20, today))
        assertEquals(21, Finance.daysUntil(10, today))
        assertEquals(18, Finance.daysUntil(31, LocalDate.of(2027, 2, 10)))
        assertNull(Finance.daysUntil(0, today))
    }

    @Test fun proyeccionConValoresIniciales() {
        val rows = Finance.project(ProjParams(), YearMonth.of(2026, 12))
        assertEquals(12, rows.size)
        assertEquals(-76_400L, rows[0].result)   // dic: 2600 + 1966 - 5330
        assertEquals(-76_400L, rows[3].result)   // mar 2027: último mes con seguro
        assertEquals(-273_000L, rows[4].result)  // abr 2027: 2600 - 5330
        assertEquals(-2_489_600L, rows.last().accumulated)
    }

    @Test fun promedioRealDeGasto() {
        fun out(d: LocalDate, c: Long) = Movement("x$d", MovType.OUT, c, Category.OTROS, d, "", 0)
        val movs = listOf(
            out(LocalDate.of(2026, 10, 5), 10_000),
            out(LocalDate.of(2026, 11, 5), 20_000),
            out(LocalDate.of(2026, 11, 9), 10_000),
            out(LocalDate.of(2026, 12, 1), 99_900), // mes actual: no cuenta
        )
        assertEquals(20_000L to 2, Finance.realMonthlyAverage(movs, YearMonth.of(2026, 12)))
        assertNull(Finance.realMonthlyAverage(emptyList(), YearMonth.of(2026, 12)))
    }

    @Test fun meses() {
        assertEquals(YearMonth.of(2027, 3), Fechas.parseMonth("2027-03"))
        assertEquals(YearMonth.of(2027, 3), Fechas.parseMonth("3/2027"))
        assertNull(Fechas.parseMonth("2027-13"))
        assertNull(Fechas.parseMonth("marzo"))
        assertEquals("dic 26", Fechas.mesCorto(YearMonth.of(2026, 12)))
        assertEquals("2027-03", Fechas.monthInput(YearMonth.of(2027, 3)))
    }

    @Test fun csv() {
        val m = Movement("1", MovType.OUT, 4550, Category.SUPERMERCADO, LocalDate.of(2026, 12, 18), "pan; leche", 1, Medio.NUBANK)
        val lines = Csv.build(listOf(m)).removePrefix("\uFEFF").lines()
        assertEquals("fecha;tipo;monto;categoria;medio;nota", lines[0])
        assertEquals("2026-12-18;Salió;45,50;Supermercado;Nubank débito;\"pan; leche\"", lines[1])
    }

    // ---- débito / crédito ----

    @Test fun debitoYCredito() {
        assertEquals(Medio.NUBANK, ok("-50 farmacia debito").medio)
        assertEquals(Medio.NUBANK, ok("-50 farmacia nubank").medio)
        assertEquals(Medio.NUBANK_CREDITO, ok("-80 supermercado credito").medio)
        val both = ok("-80 supermercado nubank credito")
        assertEquals(Medio.NUBANK_CREDITO, both.medio)
        assertEquals("supermercado", both.note)
    }

    @Test fun pagoDeFacturaNoEsGasto() {
        val e = ok("-1.200 fatura")
        assertEquals(Category.PAGO_TARJETA, e.category)
        val list = listOf(
            Movement("a", MovType.OUT, 8_000, Category.SUPERMERCADO, today, "", 0, Medio.NUBANK_CREDITO),
            Movement("b", MovType.OUT, 120_000, Category.PAGO_TARJETA, today, "fatura", 0, Medio.NUBANK),
            Movement("c", MovType.IN, 300_000, Category.TRABAJO, today, "", 0),
        )
        assertEquals(8_000L, Totals.expense(list))
        assertEquals(292_000L, Totals.balance(list))
    }

    @Test fun tarjetaPorPagar() {
        fun credit(c: Long) = Movement("x$c", MovType.OUT, c, Category.SUPERMERCADO, today, "", 0, Medio.NUBANK_CREDITO)
        fun pay(c: Long) = Movement("p$c", MovType.OUT, c, Category.PAGO_TARJETA, today, "", 0, Medio.NUBANK)
        assertEquals(15_000L, Card.pending(listOf(credit(10_000), credit(5_000))))
        assertEquals(5_000L, Card.pending(listOf(credit(10_000), credit(5_000), pay(10_000))))
        assertEquals(0L, Card.pending(listOf(pay(50_000))))
        assertTrue(Card.usesCredit(listOf(credit(1))))
        assertTrue(!Card.usesCredit(listOf(Movement("d", MovType.OUT, 1, Category.OTROS, today, "", 0, Medio.NUBANK))))
    }

    // ---- movimientos mensuales ----

    private fun rec(day: Int, start: YearMonth, last: YearMonth?) =
        Recurring("r1", MovType.OUT, 150_000, Category.ALQUILER, "alquiler", Medio.NUBANK, day, start, last)

    @Test fun mensualesPendientes() {
        val r = rec(5, YearMonth.of(2026, 12), YearMonth.of(2026, 12))
        assertEquals(listOf(YearMonth.of(2027, 1), YearMonth.of(2027, 2)), Recurrence.dueMonths(r, LocalDate.of(2027, 3, 4)))
        assertEquals(3, Recurrence.dueMonths(r, LocalDate.of(2027, 3, 5)).size)
        assertEquals(emptyList<YearMonth>(), Recurrence.dueMonths(r, LocalDate.of(2027, 1, 4)))
        // sin ningún mes anotado empieza en startMonth
        assertEquals(listOf(YearMonth.of(2026, 12)), Recurrence.dueMonths(rec(5, YearMonth.of(2026, 12), null), today))
        // tope de meses de una vez
        assertEquals(12, Recurrence.dueMonths(rec(1, YearMonth.of(2020, 1), null), today).size)
    }

    @Test fun mensualEnMesCorto() {
        val r = rec(31, YearMonth.of(2027, 1), YearMonth.of(2027, 1))
        assertEquals(LocalDate.of(2027, 2, 28), r.dueDate(YearMonth.of(2027, 2)))
        val m = r.toMovement(YearMonth.of(2027, 2), 7)
        assertEquals("rec-r1-2027-02", m.id)
        assertTrue(m.isFromRecurring)
        assertEquals(LocalDate.of(2027, 2, 28), m.date)
        assertEquals(Medio.NUBANK, m.medio)
    }
}
