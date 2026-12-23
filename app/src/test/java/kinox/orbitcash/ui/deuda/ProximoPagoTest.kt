package kinox.orbitcash.ui.deuda

import kinox.orbitcash.data.entity.Deuda
import kinox.orbitcash.domain.OrigenPago
import kinox.orbitcash.domain.PagoPendiente
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ProximoPagoTest {

    private val hoy = LocalDate.of(2026, 12, 22)

    @Test
    fun `sin pagos en el periodo es la proxima vez que llega el dia`() {
        assertEquals(LocalDate.of(2026, 12, 29), deuda(29).conProximoPago(emptyList(), hoy).proximoPago)
        assertEquals(LocalDate.of(2027, 1, 10), deuda(10).conProximoPago(emptyList(), hoy).proximoPago)
        assertEquals(hoy, deuda(22).conProximoPago(emptyList(), hoy).proximoPago)
    }

    @Test
    fun `un pago que ya paso y no se hizo queda vencido`() {
        val resultado = deuda(18).conProximoPago(listOf(pago(18, pagado = false)), hoy)
        assertEquals(LocalDate.of(2026, 12, 18), resultado.proximoPago)
        assertTrue(resultado.vencida)
    }

    @Test
    fun `si ya se pago pasa al mes siguiente`() {
        val resultado = deuda(29).conProximoPago(listOf(pago(29, pagado = true)), hoy)
        assertEquals(LocalDate.of(2027, 1, 29), resultado.proximoPago)
        assertFalse(resultado.vencida)
    }

    @Test
    fun `el dia 31 usa el ultimo dia de los meses cortos`() {
        val enFebrero = LocalDate.of(2027, 2, 10)
        assertEquals(LocalDate.of(2027, 2, 28), deuda(31).conProximoPago(emptyList(), enFebrero).proximoPago)
    }

    private fun deuda(dia: Int) =
        Deuda(id = 1, nombre = "Tarjeta", saldoCentavos = 85_000, tasaAnual = 0.0, pagoMinimoCentavos = 4_500, diaPago = dia)

    private fun pago(dia: Int, pagado: Boolean) = PagoPendiente(
        OrigenPago.DEUDA, 1, "Tarjeta", 4_500, LocalDate.of(2026, 12, dia), pagado,
        inicioPeriodo = LocalDate.of(2026, 12, 16), finPeriodo = LocalDate.of(2026, 12, 31)
    )
}
