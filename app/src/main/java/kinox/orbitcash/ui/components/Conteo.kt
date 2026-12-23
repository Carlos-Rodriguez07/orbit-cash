package kinox.orbitcash.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import kotlin.math.floor

/** Los montos ruedan como un contador hasta su valor cuando se entra a la app. */
@Stable
class Conteo(terminado: Boolean = true) {
    private val avance = Animatable(if (terminado) 1f else 0f)

    /** false cuando ya no hay nada que animar y el texto se dibuja normal. */
    val activo by derivedStateOf { avance.value < 1f }
    val milis: Float get() = avance.value * DURACION_MS

    suspend fun contar() {
        avance.animateTo(1f, tween(DURACION_MS, easing = LinearEasing))
    }

    companion object {
        const val DURACION_MS = 1_700
    }
}

val LocalConteo = staticCompositionLocalOf { Conteo() }

/** Cuándo empieza y cuándo se detiene cada columna de un monto: la de la izquierda va primero. */
internal object RitmoConteo {
    private const val ENTRE_COLUMNAS_MS = 45f
    private const val DURACION_MS = 850f
    private const val DURACION_EXTRA_MS = 35f
    private const val COLUMNAS_SIN_APURO = 10f
    private val Frenado = CubicBezierEasing(0.25f, 0.6f, 0.15f, 1f)

    /** Cuántas cifras pasan antes de la verdadera: más hacia la derecha, como al contar. */
    fun pasos(caracter: Char, columna: Int): Int = if (caracter.isDigit()) (3 + columna * 2).coerceAtMost(14) else 1

    /** Cuánto le falta a la [columna] para llegar, en cifras: de [pasos] a 0. */
    fun falta(milis: Float, caracter: Char, columna: Int, columnas: Int): Float {
        // Los montos muy largos se aprietan para terminar todos a la vez.
        val lugar = columna * (COLUMNAS_SIN_APURO / (columnas - 1).coerceAtLeast(1)).coerceAtMost(1f)
        val avance = (milis - lugar * ENTRE_COLUMNAS_MS) / (DURACION_MS + lugar * DURACION_EXTRA_MS)
        return pasos(caracter, columna) * (1f - Frenado.transform(avance.coerceIn(0f, 1f)))
    }
}

/**
 * Mientras dura el [Conteo], dibuja las cifras rodando hacia arriba en vez del texto. El texto sigue
 * ahí: no cambia lo que mide ni lo que lee un lector de pantalla.
 */
@Composable
internal fun Modifier.conConteo(
    color: Color,
    texto: () -> TextLayoutResult?,
    /** Color de lo que va después del punto. */
    colorCentavos: Color = color
): Modifier {
    val conteo = LocalConteo.current
    if (!conteo.activo || LocalCifrasOcultas.current) return this
    val medidor = rememberTextMeasurer(cacheSize = 16)
    return drawWithContent {
        val medido = texto() ?: return@drawWithContent
        // En una capa aparte, para desvanecer los bordes sin tocar lo que hay detrás.
        drawContext.canvas.saveLayer(Rect(Offset.Zero, size), Paint())
        dibujarCifras(conteo.milis, medido, medidor, color, colorCentavos)
        drawRect(
            Brush.verticalGradient(
                0f to Color.Transparent, 0.2f to Color.Black, 0.8f to Color.Black, 1f to Color.Transparent
            ),
            blendMode = BlendMode.DstIn
        )
        drawContext.canvas.restore()
    }
}

private fun DrawScope.dibujarCifras(
    milis: Float, medido: TextLayoutResult, medidor: TextMeasurer, color: Color, colorCentavos: Color
) {
    val texto = medido.layoutInput.text.text
    val estilo = medido.layoutInput.style
    val punto = texto.lastIndexOf('.').let { if (it < 0) texto.length else it }
    texto.forEachIndexed { columna, caracter ->
        val pasos = RitmoConteo.pasos(caracter, columna)
        val falta = RitmoConteo.falta(milis, caracter, columna, texto.length)
        val x = medido.getBoundingBox(columna).left
        val tono = if (columna >= punto) colorCentavos else color
        // La que va saliendo por arriba y la que entra por abajo. Antes de la primera no hay nada.
        val saliendo = -floor(falta).toInt() - 1
        for (vuelta in saliendo..saliendo + 1) {
            if (vuelta <= -pasos) continue
            val cifra = if (caracter.isDigit()) '0' + Math.floorMod(caracter - '0' + vuelta, 10) else caracter
            drawText(medidor.measure(cifra.toString(), estilo), tono, Offset(x, medido.getLineTop(0) + (vuelta + falta) * size.height))
        }
    }
}
