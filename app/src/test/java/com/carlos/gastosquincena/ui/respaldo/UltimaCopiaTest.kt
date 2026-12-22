package com.carlos.gastosquincena.ui.respaldo

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class UltimaCopiaTest {

    private val hoy = LocalDate.of(2027, 1, 1)

    @Test
    fun `dice si nunca se ha guardado una copia`() {
        assertEquals("Todavía no has guardado ninguna copia.", textoUltimaCopia(null, hoy))
    }

    @Test
    fun `usa hoy y ayer para las recientes, tambien al cambiar de año`() {
        assertEquals("Última copia: hoy.", textoUltimaCopia(hoy, hoy))
        assertEquals("Última copia: ayer.", textoUltimaCopia(LocalDate.of(2026, 12, 31), hoy))
    }

    @Test
    fun `las demas llevan la fecha completa`() {
        assertEquals("Última copia: 21 de diciembre de 2026.", textoUltimaCopia(LocalDate.of(2026, 12, 21), hoy))
    }
}
