package com.misgastos.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AmountInputTest {
    private fun type(keys: String) = keys.fold("") { acc, k -> AmountInput.press(acc, k) }

    @Test fun teclado_basico() {
        assertEquals("45,9", type("45,9"))
        assertEquals(4590L, AmountInput.toCents(type("45,9")))
        assertEquals("0,5", type(",5"))
        assertEquals("12,34", type("12,345"))
        assertEquals("1234567", type("12345678"))
        assertEquals("7", type("07"))
        assertEquals("4,", type("4,,"))
        assertEquals("4", AmountInput.backspace("4,"))
    }

    @Test fun pantalla() {
        assertEquals("0", AmountInput.display(""))
        assertEquals("1.234,5", AmountInput.display("1234,5"))
        assertEquals("1.234.567", AmountInput.display("1234567"))
        assertEquals("0,", AmountInput.display("0,"))
    }

    @Test fun desde_centavos() {
        assertEquals("45,90", AmountInput.fromCents(4590))
        assertEquals("45", AmountInput.fromCents(4500))
        assertEquals("", AmountInput.fromCents(0))
    }

    @Test fun pegar() {
        assertEquals(123456L, AmountInput.parsePasted("R$ 1.234,56"))
        assertEquals(123456L, AmountInput.parsePasted("1,234.56"))
        assertEquals(123456L, AmountInput.parsePasted("1234.56"))
        assertEquals(4500L, AmountInput.parsePasted("-45"))
        assertEquals(4590L, AmountInput.parsePasted("45,9"))
        assertEquals(150000L, AmountInput.parsePasted("1.500"))
        assertEquals(8990L, AmountInput.parsePasted("Pix del 18/12 · Total: R$ 89,90"))
        assertEquals(120000000L, AmountInput.parsePasted("1.200.000"))
        assertNull(AmountInput.parsePasted("sin números"))
        assertNull(AmountInput.parsePasted("0,00"))
        assertNull(AmountInput.parsePasted("99999999"))
    }
}
