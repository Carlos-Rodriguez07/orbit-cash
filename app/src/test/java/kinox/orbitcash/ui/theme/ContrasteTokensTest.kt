package kinox.orbitcash.ui.theme

import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import kinox.orbitcash.ui.components.LUZ_A_MEDIAS
import kinox.orbitcash.ui.components.rellenoRespaldo
import kinox.orbitcash.ui.components.usarBlurVidrio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * WCAG AA (4.5:1) en ambos modos. Sobre la parte más intensa de la luz solo van [TokensColor.textoPrincipal]
 * y [TokensColor.sobreLuz]; el resto de colores aparece más abajo, donde ya se apagó.
 */
class ContrasteTokensTest {

    private val modos = mapOf("claro" to TokensClaros, "oscuro" to TokensOscuros)

    private fun contraste(texto: Color, fondo: Color): Double {
        val a = texto.compositeOver(fondo).luminance() + 0.05
        val b = fondo.luminance() + 0.05
        return (maxOf(a, b) / minOf(a, b)).toDouble()
    }

    /** La luz se apaga hacia el fondo: estos son sus tramos, del pico al final. */
    private fun luces(t: TokensColor, tramos: List<Float> = listOf(1f, LUZ_A_MEDIAS, 0.4f, 0f)) =
        listOf(t.luz, t.luzFalta).flatMap { luz -> tramos.map { luz.copy(alpha = luz.alpha * it).compositeOver(t.fondo) } }

    private fun fondos(t: TokensColor) = luces(t, listOf(0.4f, 0f))

    private fun vidrios(t: TokensColor) = luces(t).flatMap { f ->
        listOf(t.vidrioRelleno, rellenoRespaldo(t.vidrioRelleno)).map { relleno ->
            relleno.compositeOver(f)
        }
    }

    private fun textos(t: TokensColor) = mapOf(
        "principal" to t.textoPrincipal,
        "secundario" to t.textoSecundario,
        "acento" to t.acento,
        "alerta" to t.alerta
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
    fun `los textos de la barra superior de vidrio cumplen AA`() = verificar("vidrio") { t ->
        listOf(t.textoPrincipal, t.sobreLuz).flatMap { texto -> vidrios(t).map { texto to it } }
    }

    @Test
    fun `la barra de secciones cumple AA`() = verificar("barra") { t ->
        listOf(t.acento to t.superficieElevada, t.textoSecundario to t.superficieElevada)
    }

    @Test
    fun `la pildora se lee sobre la luz`() = verificar("píldora") { t ->
        // Va debajo del monto, donde la luz ya bajó de su pico.
        luces(t, listOf(LUZ_A_MEDIAS, 0.4f, 0f)).map { t.textoPrincipal to t.pastilla.compositeOver(it) }
    }

    @Test
    fun `textos directos sobre el fondo cumplen AA`() = verificar("fondo") { t ->
        listOf(t.textoPrincipal, t.textoSecundario, t.acento).flatMap { texto ->
            fondos(t).map { texto to it }
        }
    }

    @Test
    fun `texto sobre el boton principal cumple AA`() = verificar("botón") { t ->
        listOf(t.sobreAcento to t.acentoRelleno, t.sobreAlerta to t.alerta)
    }

    @Test
    fun `chip activo cumple AA`() = verificar("chip") { t ->
        listOf(t.acento to t.seleccion)
    }

    @Test
    fun `el icono se distingue sobre la tarjeta`() = verificar("ícono") { t -> listOf(t.icono to t.superficiePlana) }

    @Test
    fun `los textos de la cabecera se leen sobre la luz`() = verificar("luz") { t ->
        luces(t).flatMap { listOf(t.textoPrincipal to it, t.sobreLuz to it) }
    }

    @Test
    fun `los degradados cumplen AA`() = verificar("tarjeta") { _ ->
        listOf(Degradados.PorPagar, Degradados.Borrar).flatMap {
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
