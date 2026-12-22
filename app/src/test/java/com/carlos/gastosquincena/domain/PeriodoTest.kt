package com.carlos.gastosquincena.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class PeriodoTest {

    @Test
    fun `el dia 15 es primera quincena y el 16 es segunda`() {
        assertEquals(1, Periodo.de(LocalDate.of(2026, 11, 15)).numero)
        assertEquals(2, Periodo.de(LocalDate.of(2026, 11, 16)).numero)
    }

    @Test
    fun `la segunda quincena termina el ultimo dia del mes`() {
        assertEquals(LocalDate.of(2027, 2, 28), Periodo(2027, 2, 2).fin)
        assertEquals(LocalDate.of(2026, 12, 31), Periodo(2026, 12, 2).fin)
    }

    @Test
    fun `siguiente y anterior cruzan de año`() {
        assertEquals(Periodo(2027, 1, 1), Periodo(2026, 12, 2).siguiente())
        assertEquals(Periodo(2026, 12, 2), Periodo(2027, 1, 1).anterior())
    }

    @Test
    fun `dia 31 en un mes corto se ajusta al ultimo dia`() {
        val noviembre = YearMonth.of(2026, 11)
        assertEquals(LocalDate.of(2026, 11, 30), noviembre.dia(31))
        assertTrue(Periodo(2026, 11, 2).contiene(noviembre.dia(31)))
        assertFalse(Periodo(2026, 11, 1).contiene(noviembre.dia(31)))
    }

    @Test
    fun `por defecto la primera quincena empieza el 1 y la segunda el 16`() {
        assertEquals(LocalDate.of(2027, 3, 1), Periodo(2027, 3, 1).inicio)
        assertEquals(LocalDate.of(2027, 3, 16), Periodo(2027, 3, 2).inicio)
    }
}

class PeriodoQuincenalPersonalizadoTest {

    private val tipo = TipoPeriodo.Quincenal(10, 25)

    @Test
    fun `cada quincena va del dia despues de un pago al dia del siguiente`() {
        val primera = Periodo(2027, 1, 1, tipo)
        assertEquals(LocalDate.of(2026, 12, 26), primera.inicio)
        assertEquals(LocalDate.of(2027, 1, 10), primera.fin)
        assertEquals(LocalDate.of(2027, 1, 11), primera.siguiente().inicio)
        assertEquals(LocalDate.of(2027, 1, 25), primera.siguiente().fin)
    }

    @Test
    fun `los ultimos dias de diciembre son de la primera quincena de enero`() {
        assertEquals(Periodo(2027, 1, 1, tipo), Periodo.de(LocalDate.of(2026, 12, 28), tipo))
    }

    @Test
    fun `cada dia cae en una sola quincena, sin huecos`() {
        for (dias in listOf(15 to ULTIMO_DIA, 10 to 25, 1 to 16, 8 to ULTIMO_DIA, 7 to 27)) {
            val propio = TipoPeriodo.Quincenal(dias.first, dias.second)
            var dia = LocalDate.of(2027, 1, 1)
            while (dia.year < 2029) {
                val p = Periodo.de(dia, propio)
                assertTrue("$dias $dia", p.contiene(dia))
                assertFalse(p.siguiente().contiene(dia) || p.anterior().contiene(dia))
                dia = dia.plusDays(1)
            }
        }
    }

    @Test
    fun `si el dia de pago propio cae domingo tambien se adelanta`() {
        // Domingo 10 de enero de 2027: se paga el viernes 8.
        val cal = CalendarioPeriodos(tipo = tipo)
        assertEquals(LocalDate.of(2027, 1, 8), cal.inicio(Periodo(2027, 1, 2, tipo)))
        assertEquals(Periodo(2027, 1, 2, tipo), cal.de(LocalDate.of(2027, 1, 8)))
    }

    @Test
    fun `rechaza dias de pago demasiado juntos o que no existen`() {
        assertTrue(TipoPeriodo.diasValidos(15, ULTIMO_DIA))
        assertTrue(TipoPeriodo.diasValidos(5, 20))
        assertFalse(TipoPeriodo.diasValidos(20, 5))
        assertFalse(TipoPeriodo.diasValidos(10, 15))
        assertFalse(TipoPeriodo.diasValidos(3, ULTIMO_DIA))
        assertFalse(TipoPeriodo.diasValidos(0, 15))
        assertFalse(TipoPeriodo.diasValidos(15, 29))
        assertEquals(ULTIMO_DIA, TipoPeriodo.normalizarDia(30))
        assertEquals(27, TipoPeriodo.normalizarDia(27))
    }
}

class PeriodoMensualTest {

    @Test
    fun `con pago el ultimo dia es el mes del calendario`() {
        val febrero = Periodo.de(LocalDate.of(2027, 2, 14), TipoPeriodo.Mensual())
        assertEquals(LocalDate.of(2027, 2, 1), febrero.inicio)
        assertEquals(LocalDate.of(2027, 2, 28), febrero.fin)
        assertEquals("Febrero 2027", febrero.etiqueta())
        assertEquals("Diciembre 2026", febrero.anterior().anterior().etiqueta())
    }

    @Test
    fun `lleva el nombre del mes en que caen casi todos sus dias`() {
        val pagoEl5 = Periodo.de(LocalDate.of(2026, 12, 20), TipoPeriodo.Mensual(5))
        assertEquals("Diciembre 2026", pagoEl5.etiqueta())
        assertEquals(LocalDate.of(2026, 12, 6), pagoEl5.inicio)
        assertEquals(LocalDate.of(2027, 1, 5), pagoEl5.fin)

        val pagoEl25 = Periodo.de(LocalDate.of(2026, 12, 20), TipoPeriodo.Mensual(25))
        assertEquals("Diciembre 2026", pagoEl25.etiqueta())
        assertEquals(LocalDate.of(2026, 11, 26), pagoEl25.inicio)
    }

    @Test
    fun `cada dia cae en un solo mes, sin huecos`() {
        for (diaPago in (1..27) + ULTIMO_DIA) {
            val tipo = TipoPeriodo.Mensual(diaPago)
            var dia = LocalDate.of(2027, 1, 1)
            while (dia.year < 2029) {
                val p = Periodo.de(dia, tipo)
                assertTrue("$diaPago $dia", p.contiene(dia))
                assertFalse(p.siguiente().contiene(dia) || p.anterior().contiene(dia))
                dia = dia.plusDays(1)
            }
        }
    }

    @Test
    fun `un mes tiene un periodo mensual o dos quincenas`() {
        val mes = YearMonth.of(2026, 12)
        assertEquals(1, Periodo.delMes(mes, TipoPeriodo.Mensual(5)).size)
        assertEquals(listOf(1, 2), Periodo.delMes(mes, TipoPeriodo.Quincenal()).map { it.numero })
    }

    @Test
    fun `si los pagos caen en fin de semana el mes empieza y termina antes`() {
        // Domingo 31 de enero de 2027: se paga el viernes 29.
        val cal = CalendarioPeriodos(tipo = TipoPeriodo.Mensual())
        assertEquals("29 ene – 25 feb", cal.rango(cal.de(LocalDate.of(2027, 1, 30))))
    }
}

class PagoPendienteTest {

    /** Usa las fechas de calendario de la quincena, sin adelantos. */
    private fun pagoQueVence(fecha: LocalDate) = Periodo.de(fecha).let { q ->
        PagoPendiente(
            OrigenPago.OBLIGACION, 1, "Luz", 3_000, fecha, pagado = false,
            inicioPeriodo = q.inicio, finPeriodo = q.fin
        )
    }

    @Test
    fun `si la quincena cerro antes del vencimiento el pago queda dentro de ella`() {
        // Vence el 14, pero la 1.ª quincena cerró el 12 porque se pagó el viernes 13.
        val pago = PagoPendiente(
            OrigenPago.OBLIGACION, 1, "Luz", 3_000, LocalDate.of(2026, 11, 14), pagado = false,
            inicioPeriodo = LocalDate.of(2026, 11, 1), finPeriodo = LocalDate.of(2026, 11, 12)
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
