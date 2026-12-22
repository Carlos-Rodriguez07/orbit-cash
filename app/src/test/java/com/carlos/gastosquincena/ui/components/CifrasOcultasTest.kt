package com.carlos.gastosquincena.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class CifrasOcultasTest {

    @Test
    fun `tapa los montos y conserva el signo`() {
        assertEquals("$••••", ocultarCifras("$1,250.50"))
        assertEquals("-$••••", ocultarCifras("-$3.00"))
        assertEquals("Faltan $•••• de $••••", ocultarCifras("Faltan $20.00 de $50.00"))
    }

    @Test
    fun `no toca fechas ni porcentajes`() {
        assertEquals("Fijo · vence lun 28", ocultarCifras("Fijo · vence lun 28"))
        assertEquals("45 %", ocultarCifras("45 %"))
    }
}
