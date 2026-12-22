package com.carlos.gastosquincena.data

import org.junit.Assert.assertEquals
import org.junit.Test

class RevisionRespaldoTest {

    @Test
    fun `acepta la version actual y las anteriores`() {
        assertEquals(RevisionRespaldo.VALIDO, revisar(encabezado(version = 4)))
        assertEquals(RevisionRespaldo.VALIDO, revisar(encabezado(version = 1)))
    }

    @Test
    fun `rechaza una copia hecha con una version mas nueva`() {
        assertEquals(RevisionRespaldo.VERSION_NUEVA, revisar(encabezado(version = 5)))
        assertEquals(RevisionRespaldo.VERSION_NUEVA, revisar(encabezado(version = 300)))
    }

    @Test
    fun `rechaza una base sin version`() {
        assertEquals(RevisionRespaldo.INVALIDO, revisar(encabezado(version = 0)))
    }

    @Test
    fun `rechaza archivos vacios, cortados o de otro tipo`() {
        assertEquals(RevisionRespaldo.INVALIDO, revisar(ByteArray(0)))
        assertEquals(RevisionRespaldo.INVALIDO, revisar(encabezado(version = 4).copyOf(50)))
        assertEquals(RevisionRespaldo.INVALIDO, revisar(ByteArray(200) { 'a'.code.toByte() }))
    }

    private fun revisar(bytes: ByteArray) = revisarEncabezado(bytes, versionActual = 4)

    private fun encabezado(version: Int) = ByteArray(BYTES_ENCABEZADO).also { bytes ->
        "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII).copyInto(bytes)
        for (i in 0 until 4) bytes[60 + i] = (version shr (24 - 8 * i)).toByte()
    }
}
