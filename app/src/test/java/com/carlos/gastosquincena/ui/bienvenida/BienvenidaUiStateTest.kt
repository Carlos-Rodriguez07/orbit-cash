package com.carlos.gastosquincena.ui.bienvenida

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BienvenidaUiStateTest {

    @Test
    fun `son cuatro pasos, pero al repasar no se piden datos otra vez`() {
        assertEquals(4, BienvenidaUiState().pasos.size)
        assertEquals(listOf(Paso.PORTADA, Paso.PERIODO), BienvenidaUiState(repaso = true).pasos)
    }

    @Test
    fun `el pago fijo necesita nombre, monto y un dia que exista`() {
        val luz = PagoFijoInicial("Luz", "20", "28")
        assertTrue(luz.esValido)
        assertFalse(luz.copy(nombre = " ").esValido)
        assertFalse(luz.copy(monto = "0").esValido)
        assertFalse(luz.copy(dia = "32").esValido)
        assertFalse(luz.copy(dia = "").esValido)
    }
}
