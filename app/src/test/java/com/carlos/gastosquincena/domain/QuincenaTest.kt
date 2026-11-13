package com.carlos.gastosquincena.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class QuincenaTest {

    @Test
    fun `el dia 15 es primera quincena y el 16 es segunda`() {
        assertEquals(1, Quincena.de(LocalDate.of(2026, 11, 15)).numero)
        assertEquals(2, Quincena.de(LocalDate.of(2026, 11, 16)).numero)
    }

    @Test
    fun `la segunda quincena termina el ultimo dia del mes`() {
        assertEquals(LocalDate.of(2027, 2, 28), Quincena(2027, 2, 2).fin)
        assertEquals(LocalDate.of(2026, 12, 31), Quincena(2026, 12, 2).fin)
    }

    @Test
    fun `siguiente y anterior cruzan de año`() {
        assertEquals(Quincena(2027, 1, 1), Quincena(2026, 12, 2).siguiente())
        assertEquals(Quincena(2026, 12, 2), Quincena(2027, 1, 1).anterior())
    }

    @Test
    fun `dia 31 en un mes corto se ajusta al ultimo dia`() {
        val q = Quincena(2026, 11, 2)
        assertEquals(LocalDate.of(2026, 11, 30), q.fechaDelMes(31))
        assertTrue(q.contiene(q.fechaDelMes(31)))
        assertFalse(Quincena(2026, 11, 1).contiene(q.fechaDelMes(31)))
    }
}

class PagoPendienteTest {

    /** Usa las fechas de calendario de la quincena, sin adelantos. */
    private fun pagoQueVence(fecha: LocalDate) = Quincena.de(fecha).let { q ->
        PagoPendiente(
            OrigenPago.OBLIGACION, 1, "Luz", 3_000, fecha, pagado = false,
            inicioQuincena = q.inicio, finQuincena = q.fin
        )
    }

    @Test
    fun `si la quincena cerro antes del vencimiento el pago queda dentro de ella`() {
        // Vence el 14, pero la 1.ª quincena cerró el 12 porque se pagó el viernes 13.
        val pago = PagoPendiente(
            OrigenPago.OBLIGACION, 1, "Luz", 3_000, LocalDate.of(2026, 11, 14), pagado = false,
            inicioQuincena = LocalDate.of(2026, 11, 1), finQuincena = LocalDate.of(2026, 11, 12)
        )
        assertEquals(LocalDate.of(2026, 11, 12), pago.fechaDeRegistro(LocalDate.of(2026, 11, 13)))
    }

    @Test
    fun `una quincena futura no se puede pagar hasta su primer dia`() {
        val pago = pagoQueVence(LocalDate.of(2026, 11, 30))
        assertEquals(LocalDate.of(2026, 11, 16), pago.disponibleDesde)
        assertFalse(pago.sePuedePagar(LocalDate.of(2026, 11, 15)))
        assertTrue(pago.sePuedePagar(LocalDate.of(2026, 11, 16)))
    }

    @Test
    fun `una quincena pasada se puede seguir pagando`() {
        assertTrue(pagoQueVence(LocalDate.of(2026, 10, 30)).sePuedePagar(LocalDate.of(2026, 11, 9)))
    }

    @Test
    fun `pagar dentro de la quincena del vencimiento usa la fecha de hoy`() {
        val hoy = LocalDate.of(2026, 11, 9)
        assertEquals(hoy, pagoQueVence(LocalDate.of(2026, 11, 15)).fechaDeRegistro(hoy))
    }

    @Test
    fun `pagar una quincena futura queda en esa quincena`() {
        val vence = LocalDate.of(2026, 11, 30)
        assertEquals(vence, pagoQueVence(vence).fechaDeRegistro(LocalDate.of(2026, 11, 9)))
    }

    @Test
    fun `pagar otro mes queda en ese mes`() {
        val vence = LocalDate.of(2026, 12, 15)
        assertEquals(vence, pagoQueVence(vence).fechaDeRegistro(LocalDate.of(2026, 11, 9)))
    }

    @Test
    fun `pagar tarde una quincena pasada queda en esa quincena`() {
        val vence = LocalDate.of(2026, 10, 30)
        assertEquals(vence, pagoQueVence(vence).fechaDeRegistro(LocalDate.of(2026, 11, 9)))
    }
}

class DineroTest {

    @Test
    fun `convierte texto a centavos`() {
        assertEquals(1250L, Dinero.aCentavos("12.50"))
        assertEquals(1200L, Dinero.aCentavos("12"))
        assertEquals(125050L, Dinero.aCentavos("1,250.50"))
        assertEquals(1235L, Dinero.aCentavos("12.345"))
    }

    @Test
    fun `rechaza montos invalidos`() {
        assertNull(Dinero.aCentavos(""))
        assertNull(Dinero.aCentavos("abc"))
        assertNull(Dinero.aCentavos("0"))
        assertNull(Dinero.aCentavos("-5"))
    }

    @Test
    fun `formatea centavos`() {
        assertEquals("$1,250.50", Dinero.formatear(125050))
        assertEquals("-$5.00", Dinero.formatear(-500))
    }
}
