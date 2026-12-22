package com.carlos.gastosquincena.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PistaTest {

    @Test
    fun `salen de a una y no se repiten`() {
        val vistas = mutableSetOf<Pista>()
        val mostradas = generateSequence {
            pistaPara(hayGastos = true, hayPagosPorHacer = true, vistas)?.also { vistas += it }
        }.toList()
        assertEquals(listOf(Pista.PRIMER_GASTO, Pista.PAGAR, Pista.DESLIZAR), mostradas)
    }

    @Test
    fun `sin gastos ni pagos no hay nada que explicar`() {
        assertNull(pistaPara(hayGastos = false, hayPagosPorHacer = false, emptySet()))
    }
}
