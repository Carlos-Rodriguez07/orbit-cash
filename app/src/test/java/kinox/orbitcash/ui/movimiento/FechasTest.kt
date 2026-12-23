package kinox.orbitcash.ui.movimiento

import kinox.orbitcash.ui.components.enTexto
import kinox.orbitcash.ui.components.semanas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class FechasTest {

    private val hoy = LocalDate.of(2026, 12, 22)

    @Test
    fun `la fecha corta dice hoy y ayer`() {
        assertEquals("Hoy, 22 dic", fechaCorta(hoy, hoy))
        assertEquals("Ayer, 21 dic", fechaCorta(hoy.minusDays(1), hoy))
        assertEquals("Vie 18 dic", fechaCorta(LocalDate.of(2026, 12, 18), hoy))
    }

    @Test
    fun `la fecha completa va en mayuscula inicial`() = assertEquals("Martes 22 de diciembre", hoy.enTexto())

    @Test
    fun `el calendario empieza en lunes y tiene todos los dias`() {
        // El 1 de diciembre de 2026 es martes.
        val semanas = YearMonth.of(2026, 12).semanas()
        assertNull(semanas.first()[0])
        assertEquals(LocalDate.of(2026, 12, 1), semanas.first()[1])
        assertEquals(31, semanas.flatten().filterNotNull().size)
        assertEquals(LocalDate.of(2026, 12, 21), semanas[3][0])
    }
}
