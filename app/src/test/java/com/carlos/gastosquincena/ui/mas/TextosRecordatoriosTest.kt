package com.carlos.gastosquincena.ui.mas

import com.carlos.gastosquincena.domain.Recordatorios
import org.junit.Assert.assertEquals
import org.junit.Test

class TextosRecordatoriosTest {

    @Test
    fun `escribe las horas en formato de 12 horas`() {
        assertEquals(
            listOf("12:00 a. m.", "9:00 a. m.", "12:00 m.", "6:00 p. m."),
            listOf(0, 9, 12, 18).map(::textoHora)
        )
    }

    @Test
    fun `resume los ajustes en una linea`() {
        assertEquals("Desactivados", Recordatorios().descripcion())
        assertEquals("1 día antes, a las 9:00 a. m.", Recordatorios(activos = true).descripcion())
        assertEquals("El mismo día, a las 8:00 p. m.", Recordatorios(true, 20, 0).descripcion())
    }
}
