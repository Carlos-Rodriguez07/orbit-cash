package kinox.orbitcash.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class VencimientosTest {

    private val hoy = LocalDate.of(2026, 12, 22)

    @Test
    fun `es este mes si el dia no ha pasado, contando hoy`() {
        assertEquals(LocalDate.of(2026, 12, 29), proximaFecha(29, hoy))
        assertEquals(hoy, proximaFecha(22, hoy))
        assertEquals(LocalDate.of(2027, 1, 10), proximaFecha(10, hoy))
    }

    @Test
    fun `el dia 31 usa el ultimo dia de los meses cortos`() {
        assertEquals(LocalDate.of(2027, 2, 28), proximaFecha(31, LocalDate.of(2027, 2, 10)))
    }
}
