package com.carlos.gastosquincena.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

class RecordatoriosTest {

    private val hoy = LocalDate.of(2026, 12, 21)

    @Test
    fun `avisa los proximos y los recien vencidos, primero el mas urgente`() {
        val pagos = listOf(pago(5), pago(2), pago(0), pago(-1), pago(-3), pago(-4), pago(1, pagado = true))
        assertEquals(listOf(-3L, -1L, 0L, 2L), pagosPorAvisar(pagos, hoy, diasAntes = 2).map { it.refId })
    }

    @Test
    fun `con cero dias de anticipacion avisa el mismo dia`() {
        assertEquals(listOf(0L), pagosPorAvisar(listOf(pago(0), pago(1)), hoy, diasAntes = 0).map { it.refId })
    }

    @Test
    fun `espera a la hora de hoy o a la de mañana si ya paso`() {
        val alas8 = LocalDateTime.of(2026, 12, 31, 8, 30)
        assertEquals(Duration.ofMinutes(30), esperaHasta(9, alas8))
        assertEquals(Duration.ofMinutes(23 * 60 + 30), esperaHasta(8, alas8))
        assertEquals(Duration.ofHours(24), esperaHasta(9, LocalDateTime.of(2026, 12, 31, 9, 0)))
    }

    @Test
    fun `dice cuando vence con palabras`() {
        val textos = listOf(3L, 1L, 0L, -1L, -2L).map { textoVencimiento(hoy.plusDays(it), hoy) }
        assertEquals(
            listOf("vence en 3 días", "vence mañana", "vence hoy", "venció ayer", "venció hace 2 días"), textos
        )
    }

    /** El id del pago dice en cuántos días vence. */
    private fun pago(enDias: Long, pagado: Boolean = false) = PagoPendiente(
        OrigenPago.OBLIGACION, enDias, "Luz", 2_000, hoy.plusDays(enDias), pagado,
        inicioPeriodo = LocalDate.of(2026, 12, 16), finPeriodo = LocalDate.of(2026, 12, 31)
    )
}
