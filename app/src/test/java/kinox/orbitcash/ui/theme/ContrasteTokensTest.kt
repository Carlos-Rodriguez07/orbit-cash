package kinox.orbitcash.ui.theme

import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import kinox.orbitcash.ui.components.rellenoRespaldo
import kinox.orbitcash.ui.components.usarBlurVidrio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WCAG AA (4.5:1) en ambos modos. Los resplandores están en esquinas opuestas y no se tocan, así
 * que el peor caso es el pico de uno de ellos con el vidrio encima.
 */
class ContrasteTokensTest {

    private val modos = mapOf("claro" to TokensClaros, "oscuro" to TokensOscuros)

    private fun contraste(texto: Color, fondo: Color): Double {
        val a = texto.compositeOver(fondo).luminance() + 0.05
        val b = fondo.luminance() + 0.05
        return (maxOf(a, b) / minOf(a, b)).toDouble()
    }

    private fun fondos(t: TokensColor) =
        listOf(t.fondo, t.resplandor1.compositeOver(t.fondo), t.resplandor2.compositeOver(t.fondo))

    private fun vidrios(t: TokensColor) = fondos(t).flatMap { f ->
        listOf(t.vidrioRelleno, rellenoRespaldo(t.vidrioRelleno)).map { relleno ->
            t.vidrioBrillo.compositeOver(relleno.compositeOver(f))
        }
    }

    private fun textos(t: TokensColor) = mapOf(
        "principal" to t.textoPrincipal,
        "secundario" to t.textoSecundario,
        "ingreso" to t.ingreso,
        "gasto" to t.gasto,
        "pendiente" to t.pendiente
    )

    private fun verificar(descripcion: String, pares: (TokensColor) -> List<Pair<Color, Color>>) {
        modos.forEach { (modo, t) ->
            val peor = pares(t).minOf { (texto, fondo) -> contraste(texto, fondo) }
            assertTrue("$descripcion en modo $modo: $peor", peor >= 4.5)
        }
    }

    @Test
    fun `textos sobre superficie plana cumplen AA`() = verificar("plana") { t ->
        textos(t).values.map { it to t.superficiePlana }
    }

    @Test
    fun `textos sobre vidrio cumplen AA`() = verificar("vidrio") { t ->
        textos(t).values.flatMap { texto -> vidrios(t).map { texto to it } }
    }

    @Test
    fun `textos directos sobre el fondo cumplen AA`() = verificar("fondo") { t ->
        listOf(t.textoPrincipal, t.textoSecundario, t.acento).flatMap { texto ->
            fondos(t).map { texto to it }
        }
    }

    @Test
    fun `texto sobre el boton principal cumple AA`() = verificar("botón") { t ->
        listOf(t.sobreAcento to t.acento)
    }

    @Test
    fun `chip activo cumple AA`() = verificar("chip") { t ->
        listOf(t.acento to t.acento.copy(alpha = 0.15f).compositeOver(t.superficiePlana))
    }

    @Test
    fun `el icono se distingue sobre la tarjeta`() = verificar("ícono") { t -> listOf(t.icono to t.superficiePlana) }

    @Test
    fun `los textos de la cabecera se leen sobre la luz`() = verificar("luz") { t ->
        // La luz se apaga hacia el fondo y en la esquina se le suma el reflejo.
        val fondos = listOf(t.luz, t.luzFalta).flatMap { luz ->
            listOf(1f, 0.85f, 0.38f, 0f).map { luz.copy(alpha = it).compositeOver(t.fondo) }
        }
        fondos.flatMap { listOf(t.textoPrincipal to it, t.sobreLuz to it) } +
            fondos.map { t.textoPrincipal to t.luzReflejo.compositeOver(it) }
    }

    @Test
    fun `las tarjetas de pago cumplen AA`() = verificar("tarjeta") { _ ->
        listOf(TarjetasPago.ConTiempo, TarjetasPago.Pronto, TarjetasPago.Vencido).flatMap {
            listOf(it.texto to it.arriba, it.texto to it.abajo, Color.White to it.texto)
        }
    }

    @Test
    fun `sin haze o en API menor a 31 no hay blur`() {
        assertTrue(usarBlurVidrio(hayHaze = true, sdk = Build.VERSION_CODES.S))
        assertFalse(usarBlurVidrio(hayHaze = true, sdk = Build.VERSION_CODES.R))
        assertFalse(usarBlurVidrio(hayHaze = false, sdk = Build.VERSION_CODES.S))
    }

    @Test
    fun `el respaldo sube la opacidad un 25 por ciento`() {
        assertEquals(0.75f, rellenoRespaldo(Color.White.copy(alpha = 0.60f)).alpha, 0.01f)
    }
}
