package com.carlos.gastosquincena.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CalendarioQuincenasTest {

    private val cal = CalendarioQuincenas()

    @Test
    fun `si el 15 cae domingo la segunda quincena empieza el viernes 13`() {
        val q = Quincena(2026, 11, 2)
        assertEquals(LocalDate.of(2026, 11, 13), cal.inicio(q))
        assertEquals(LocalDate.of(2026, 11, 12), cal.fin(Quincena(2026, 11, 1)))
        assertEquals(q, cal.de(LocalDate.of(2026, 11, 13)))
        assertEquals("13–30 nov", cal.rango(q))
    }

    @Test
    fun `si el 15 es dia habil todo queda igual`() {
        // 15 de diciembre de 2026 es martes.
        assertEquals(LocalDate.of(2026, 12, 16), cal.inicio(Quincena(2026, 12, 2)))
        assertEquals(Quincena(2026, 12, 1), cal.de(LocalDate.of(2026, 12, 15)))
    }

    @Test
    fun `el 15 de septiembre es feriado`() {
        // Martes 15 de septiembre de 2026: se paga el lunes 14.
        assertEquals(LocalDate.of(2026, 9, 14), cal.inicio(Quincena(2026, 9, 2)))
    }

    @Test
    fun `si el ultimo dia del mes cae domingo la quincena del mes siguiente empieza antes`() {
        // Domingo 31 de enero de 2027: se paga el viernes 29.
        val q = Quincena(2027, 2, 1)
        assertEquals(LocalDate.of(2027, 1, 29), cal.inicio(q))
        assertEquals(q, cal.de(LocalDate.of(2027, 1, 30)))
        assertEquals("29 ene – 15 feb", cal.rango(q))
    }

    @Test
    fun `un adelanto fuera de su ventana se ignora`() {
        // El error que cerraba la app: diciembre adelantado al 13 de noviembre vaciaba la 2.ª de noviembre.
        val dic = Quincena(2026, 12, 1)
        val nov = Quincena(2026, 11, 2)
        val roto = CalendarioQuincenas(mapOf(dic to LocalDate.of(2026, 11, 13)))
        assertEquals(LocalDate.of(2026, 12, 1), roto.inicio(dic))
        assertEquals(LocalDate.of(2026, 11, 30), roto.fin(nov))
        assertFalse(CalendarioQuincenas.adelantoPermitido(dic, LocalDate.of(2026, 11, 13)))
        assertTrue(CalendarioQuincenas.adelantoPermitido(dic, LocalDate.of(2026, 11, 27)))
    }

    @Test
    fun `un adelanto manual manda sobre la regla automatica`() {
        // 15 de octubre de 2026 es jueves, pero la empresa pagó el martes 13.
        val q = Quincena(2026, 10, 2)
        val conAdelanto = CalendarioQuincenas(mapOf(q to LocalDate.of(2026, 10, 13)))
        assertEquals(LocalDate.of(2026, 10, 13), conAdelanto.inicio(q))
        assertEquals(LocalDate.of(2026, 10, 12), conAdelanto.fin(Quincena(2026, 10, 1)))
        assertTrue(conAdelanto.tieneAdelantoManual(q))
        assertFalse(cal.tieneAdelantoManual(q))
        assertEquals(q, conAdelanto.de(LocalDate.of(2026, 10, 14)))
    }
}
