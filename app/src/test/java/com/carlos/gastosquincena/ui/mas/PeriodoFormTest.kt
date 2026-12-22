package com.carlos.gastosquincena.ui.mas

import com.carlos.gastosquincena.domain.TipoPeriodo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class PeriodoFormTest {

    @Test
    fun `abrir y guardar sin cambios deja el mismo periodo`() {
        for (tipo in listOf(TipoPeriodo.Quincenal(), TipoPeriodo.Quincenal(10, 25), TipoPeriodo.Mensual(5))) {
            assertEquals(tipo, tipo.aFormulario().tipo)
        }
    }

    @Test
    fun `el 30 se toma como el ultimo dia`() {
        assertEquals(TipoPeriodo.Quincenal(), PeriodoForm(primerPago = "15", segundoPago = "30").tipo)
        assertEquals("Cada quincena · 15 y último día", TipoPeriodo.Quincenal().descripcion())
    }

    @Test
    fun `explica los dias que no sirven, pero no regaña por un campo vacio`() {
        assertNotNull(PeriodoForm(primerPago = "20", segundoPago = "5").error)
        assertNotNull(PeriodoForm(mensual = true, diaPago = "45").error)
        assertNotNull(PeriodoForm(mensual = true, diaPago = "0").error)

        val vacio = PeriodoForm(primerPago = "")
        assertNull(vacio.error)
        assertNull(vacio.tipo)
    }

    @Test
    fun `muestra las fechas del periodo actual`() {
        val hoy = LocalDate.of(2026, 12, 21)
        assertEquals("16–31 dic", PeriodoForm().rangoActual(hoy))
        assertEquals("25 nov – 24 dic", PeriodoForm(mensual = true, diaPago = "24").rangoActual(hoy))
    }
}
