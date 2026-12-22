package com.carlos.gastosquincena.domain

import com.carlos.gastosquincena.data.entity.Movimiento
import com.carlos.gastosquincena.data.entity.MovimientoConCategoria
import com.carlos.gastosquincena.data.entity.TipoMovimiento
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ActividadPorDiaTest {

    private val hoy = LocalDate.of(2027, 1, 1)

    @Test
    fun `agrupa por dia y conserva el orden`() {
        val dias = listOf(item(4, hoy), item(3, hoy), item(2, hoy.minusDays(1)), item(1, hoy.minusDays(5))).porDia()
        assertEquals(listOf(hoy, hoy.minusDays(1), hoy.minusDays(5)), dias.map { it.fecha })
        assertEquals(listOf(4L, 3L), dias.first().movimientos.map { it.movimiento.id })
    }

    @Test
    fun `nombra hoy y ayer, y los demas con su fecha`() {
        assertEquals("Hoy", tituloDelDia(hoy, hoy))
        assertEquals("Ayer", tituloDelDia(LocalDate.of(2026, 12, 31), hoy))
        assertEquals("Lunes 14 de diciembre", tituloDelDia(LocalDate.of(2026, 12, 14), hoy))
    }

    private fun item(id: Long, fecha: LocalDate) = MovimientoConCategoria(
        Movimiento(id, TipoMovimiento.GASTO, 100, "Café", fecha.toEpochDay(), null), "Comida"
    )
}
