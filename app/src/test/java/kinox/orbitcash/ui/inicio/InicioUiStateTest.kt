package kinox.orbitcash.ui.inicio

import java.time.LocalDate
import kinox.orbitcash.domain.OrigenPago
import kinox.orbitcash.domain.PagoPendiente
import org.junit.Assert.assertEquals
import org.junit.Test

class InicioUiStateTest {

    @Test
    fun `lo pendiente se muestra aparte y no se resta del dinero`() {
        val estado = InicioUiState(dineroCentavos = 27_000, pagos = listOf(pago(5_000), pago(2_000, pagado = true)))
        assertEquals(27_000L, estado.dineroCentavos)
        assertEquals(5_000L, estado.pendienteCentavos)
        assertEquals(0L, estado.noAlcanzaCentavos)
    }

    @Test
    fun `avisa cuanto falta si el dinero no cubre lo pendiente`() {
        assertEquals(3_000L, InicioUiState(dineroCentavos = 2_000, pagos = listOf(pago(5_000))).noAlcanzaCentavos)
    }

    private fun pago(centavos: Long, pagado: Boolean = false) = PagoPendiente(
        OrigenPago.OBLIGACION, 1, "Luz", centavos, LocalDate.of(2026, 12, 28), movimientoId = if (pagado) 1 else null
    )
}
