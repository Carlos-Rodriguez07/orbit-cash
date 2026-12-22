package kinox.orbitcash.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class UrgenciaTest {

    private val hoy = LocalDate.of(2026, 12, 21)

    private fun pago(nombre: String, dias: Long, pagado: Boolean = false) = PagoPendiente(
        OrigenPago.OBLIGACION, 1, nombre, 1_000, hoy.plusDays(dias), pagado,
        inicioPeriodo = LocalDate.of(2026, 12, 16), finPeriodo = LocalDate.of(2026, 12, 31)
    )

    @Test
    fun `la urgencia depende de los dias que faltan`() {
        assertEquals(Urgencia.VENCIDO, pago("a", -1).urgencia(hoy))
        assertEquals(Urgencia.PRONTO, pago("a", 0).urgencia(hoy))
        assertEquals(Urgencia.PRONTO, pago("a", 3).urgencia(hoy))
        assertEquals(Urgencia.CON_TIEMPO, pago("a", 4).urgencia(hoy))
    }

    @Test
    fun `un pago hecho no es urgente aunque su fecha haya pasado`() {
        assertEquals(Urgencia.PAGADO, pago("a", -5, pagado = true).urgencia(hoy))
    }

    @Test
    fun `primero lo que vence antes y al final lo pagado`() {
        val pagos = listOf(pago("pagado", -3, pagado = true), pago("agua", 9), pago("luz", -1), pago("gas", 2))
        assertEquals(listOf("luz", "gas", "agua", "pagado"), pagos.porUrgencia().map { it.nombre })
    }
}
