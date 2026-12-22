package com.carlos.gastosquincena.domain

import com.carlos.gastosquincena.data.entity.Frecuencia
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class VencimientosTest {

    @Test
    fun `un pago mensual vence solo en la quincena de su dia`() {
        assertEquals(emptyList<LocalDate>(), vencimientosEn(Periodo(2026, 11, 1), Frecuencia.MENSUAL, 31))
        assertEquals(
            listOf(LocalDate.of(2026, 11, 30)),
            vencimientosEn(Periodo(2026, 11, 2), Frecuencia.MENSUAL, 31)
        )
    }

    @Test
    fun `un pago quincenal vence una vez en cada quincena`() {
        assertEquals(
            listOf(LocalDate.of(2027, 2, 15)),
            vencimientosEn(Periodo(2027, 2, 1), Frecuencia.QUINCENAL, 15)
        )
        assertEquals(
            listOf(LocalDate.of(2027, 2, 28)),
            vencimientosEn(Periodo(2027, 2, 2), Frecuencia.QUINCENAL, 15)
        )
    }

    @Test
    fun `un periodo que cruza de mes toma el vencimiento del mes que le toca`() {
        val p = Periodo(2027, 1, 1, TipoPeriodo.Quincenal(10, 25))   // 26 dic – 10 ene
        assertEquals(listOf(LocalDate.of(2026, 12, 31)), vencimientosEn(p, Frecuencia.MENSUAL, 31))
        assertEquals(listOf(LocalDate.of(2027, 1, 5)), vencimientosEn(p, Frecuencia.MENSUAL, 5))
    }

    @Test
    fun `en un periodo mensual un pago quincenal vence dos veces`() {
        assertEquals(
            listOf(LocalDate.of(2027, 2, 5), LocalDate.of(2027, 2, 20)),
            vencimientosEn(Periodo(2027, 2, 1, TipoPeriodo.Mensual()), Frecuencia.QUINCENAL, 5)
        )
    }

    @Test
    fun `en un año no se pierde ni se repite ningun vencimiento`() {
        for (tipo in listOf(TipoPeriodo.Quincenal(), TipoPeriodo.Quincenal(10, 25), TipoPeriodo.Quincenal(7, 27)) +
            ((1..27) + ULTIMO_DIA).map { TipoPeriodo.Mensual(it) }
        ) {
            for (dia in 1..31) {
                assertEquals("$tipo día $dia", 12, vencimientosDe2027(tipo, Frecuencia.MENSUAL, dia))
            }
            for (dia in 1..15) {
                assertEquals("$tipo día $dia", 24, vencimientosDe2027(tipo, Frecuencia.QUINCENAL, dia))
            }
        }
    }

    private fun vencimientosDe2027(tipo: TipoPeriodo, frecuencia: Frecuencia, dia: Int): Int =
        generateSequence(Periodo(2026, 12, 1, tipo)) { it.siguiente() }
            .takeWhile { it.anio < 2029 }
            .flatMap { vencimientosEn(it, frecuencia, dia) }
            .count { it.year == 2027 }
}
