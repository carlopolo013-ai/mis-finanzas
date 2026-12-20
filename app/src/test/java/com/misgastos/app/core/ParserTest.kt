package com.misgastos.app.core

import java.time.LocalDate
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
}
