package com.carlos.gastosquincena.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class TecladoMontoTest {

    private fun escribir(teclas: String) = teclas.fold("", TecladoMonto::agregar)

    @Test
    fun `escribe montos con y sin centavos`() {
        assertEquals("3", escribir("3"))
        assertEquals("12.50", escribir("12.50"))
        assertEquals(1_250L, Dinero.aCentavos(escribir("12.50")))
        assertEquals(1_200L, Dinero.aCentavos(escribir("12.")))
    }

    @Test
    fun `empezar con punto escribe cero punto`() {
        assertEquals("0.75", escribir(".75"))
    }

    @Test
    fun `ignora lo que no cabe`() {
        assertEquals("1.23", escribir("1.2345"))
        assertEquals("1.2", escribir("1..2"))
        assertEquals("5", escribir("005"))
        assertEquals("1234567", escribir("123456789"))
    }

    @Test
    fun `borrar quita lo ultimo y no falla si esta vacio`() {
        assertEquals("12", TecladoMonto.borrar("12."))
        assertEquals("", TecladoMonto.borrar(""))
    }
}
