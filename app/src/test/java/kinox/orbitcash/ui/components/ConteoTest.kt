package kinox.orbitcash.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConteoTest {

    private fun faltas(monto: String, milis: Float) =
        monto.mapIndexed { i, c -> RitmoConteo.falta(milis, c, i, monto.length) }

    @Test
    fun `al empezar ninguna cifra esta en su lugar`() {
        assertTrue(faltas("$348.00", 0f).all { it >= 1f })
    }

    @Test
    fun `al terminar todas llegaron, aunque el monto sea muy largo`() {
        listOf("$0.00", "$348.00", "-$99,999.99", "-$1,234,567,890.00").forEach { monto ->
            faltas(monto, Conteo.DURACION_MS.toFloat()).forEach { assertEquals(monto, 0f, it, 0.001f) }
        }
    }

    @Test
    fun `se detienen de izquierda a derecha`() {
        val faltas = faltas("888888", 900f)
        assertEquals(faltas.sorted(), faltas)
    }
}
