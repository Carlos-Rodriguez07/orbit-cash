package com.carlos.gastosquincena.ui.inicio

import com.carlos.gastosquincena.domain.OrigenPago
import com.carlos.gastosquincena.domain.PagoPendiente
import com.carlos.gastosquincena.domain.ResumenPeriodo
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class InicioUiStateTest {

    @Test
    fun `lo pendiente ya no cuenta como dinero que te queda`() {
        val estado = InicioUiState(resumen = ResumenPeriodo(50_000, 10_000), pagos = listOf(pago(15_000)))
        assertEquals(25_000L, estado.teQuedanCentavos)
        assertEquals(0.5f, estado.fraccionUsada)
    }

    @Test
    fun `pagar no cambia lo que te queda`() {
        val antes = InicioUiState(resumen = ResumenPeriodo(50_000, 10_000), pagos = listOf(pago(15_000)))
        val despues = InicioUiState(
            resumen = ResumenPeriodo(50_000, 25_000), pagos = listOf(pago(15_000).copy(pagado = true))
        )
        assertEquals(antes.teQuedanCentavos, despues.teQuedanCentavos)
        assertEquals(antes.fraccionUsada, despues.fraccionUsada)
    }

    @Test
    fun `si no alcanza queda en negativo`() {
        assertEquals(-5_000L, InicioUiState(pagos = listOf(pago(5_000))).teQuedanCentavos)
    }

    private fun pago(centavos: Long) = PagoPendiente(
        OrigenPago.OBLIGACION, 1, "Luz", centavos, LocalDate.of(2026, 12, 28), pagado = false,
        inicioPeriodo = LocalDate.of(2026, 12, 16), finPeriodo = LocalDate.of(2026, 12, 31)
    )
}
