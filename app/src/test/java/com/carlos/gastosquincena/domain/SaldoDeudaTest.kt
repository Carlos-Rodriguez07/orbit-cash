package com.carlos.gastosquincena.domain

import com.carlos.gastosquincena.data.entity.Deuda
import org.junit.Assert.assertEquals
import org.junit.Test

class SaldoDeudaTest {

    private val deuda = Deuda(
        id = 1,
        nombre = "Tarjeta",
        saldoCentavos = 10_000,
        tasaAnual = 24.0,
        pagoMinimoCentavos = 2_500,
        diaPago = 15
    )

    @Test
    fun `un pago parcial baja el saldo y la deuda sigue activa`() {
        assertEquals(deuda.copy(saldoCentavos = 7_500), deuda.conPago(2_500))
    }

    @Test
    fun `pagar todo el saldo deja la deuda saldada`() {
        assertEquals(deuda.copy(saldoCentavos = 0, activa = false), deuda.conPago(10_000))
    }

    @Test
    fun `pagar de mas no deja el saldo negativo`() {
        assertEquals(deuda.copy(saldoCentavos = 0, activa = false), deuda.conPago(12_000))
    }

    @Test
    fun `quitar un pago devuelve el monto al saldo`() {
        assertEquals(deuda, deuda.conPago(2_500).sinPago(2_500))
    }

    @Test
    fun `quitar el pago que saldo la deuda la reactiva`() {
        assertEquals(deuda, deuda.conPago(10_000).sinPago(10_000))
    }

    @Test
    fun `quitar un pago no reactiva una deuda archivada con saldo`() {
        val archivada = deuda.copy(activa = false)

        assertEquals(archivada.copy(saldoCentavos = 12_500), archivada.sinPago(2_500))
    }

    @Test
    fun `volver a aplicar un pago no reactiva una deuda archivada con saldo`() {
        val archivada = deuda.copy(activa = false)

        assertEquals(archivada, archivada.sinPago(2_500).conPago(2_500))
    }
}
