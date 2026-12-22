package kinox.orbitcash.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kinox.orbitcash.ui.theme.LocalTokens

/**
 * Gota de agua sobre la tarjeta: no tiene relleno, se ve lo que hay detrás. La delatan el borde,
 * la sombra que deja afuera, la luz que junta abajo a la derecha y un brillo arriba a la izquierda.
 * Son solo degradados, sin blur, para que las listas largas no se traben.
 */
fun Modifier.gotaCristal(): Modifier = composed {
    val t = LocalTokens.current
    drawWithCache {
        fun Color.por(factor: Float) = copy(alpha = alpha * factor)
        val radio = size.minDimension / 2
        val centro = Offset(size.width / 2, size.height / 2)
        val diagonal = Offset(radio, radio) * 0.7f
        val borde = 1.dp.toPx()
        val contorno = Path().apply { addOval(Rect(centro, radio)) }

        val centroSombra = centro + Offset(1.dp.toPx(), 2.dp.toPx())
        val radioSombra = radio * 1.2f
        val sombra = Brush.radialGradient(
            0.75f to t.gotaSombra,
            1f to t.gotaSombra.por(0f),
            center = centroSombra,
            radius = radioSombra
        )
        // Dentro de una gota la sombra queda del lado de la luz, y la luz se junta en el opuesto.
        val sombraInterior = Brush.radialGradient(
            0.70f to t.gotaSombra.por(0f),
            1f to t.gotaSombra.por(0.6f),
            center = centro + diagonal * 0.25f,
            radius = radio * 1.2f
        )
        val luzInterior = Brush.radialGradient(
            0.70f to t.gotaLuz.por(0f),
            1f to t.gotaLuz.por(0.45f),
            center = centro - diagonal * 0.25f,
            radius = radio * 1.2f
        )
        val filoSombra = Brush.linearGradient(
            listOf(t.gotaSombra.por(0.9f), t.gotaSombra.por(0.5f)), centro - diagonal, centro + diagonal
        )
        val filoLuz = Brush.linearGradient(
            listOf(t.gotaLuz.por(0.7f), t.gotaLuz.por(0.15f), t.gotaLuz.por(0.6f)), centro - diagonal, centro + diagonal
        )
        val tamanoBrillo = Size(radio * 0.34f, radio * 0.17f)
        val centroBrillo = centro - diagonal * 0.9f
        onDrawBehind {
            // Solo por fuera: si no, oscurecería el interior transparente.
            clipPath(contorno, ClipOp.Difference) { drawCircle(sombra, radioSombra, centroSombra) }
            drawCircle(sombraInterior, radio, centro)
            drawCircle(luzInterior, radio, centro)
            drawCircle(filoSombra, radio - borde / 2, centro, style = Stroke(borde))
            drawCircle(filoLuz, radio - borde / 2, centro, style = Stroke(borde))
            rotate(-45f, centroBrillo) {
                drawOval(
                    t.gotaLuz,
                    centroBrillo - Offset(tamanoBrillo.width / 2, tamanoBrillo.height / 2),
                    tamanoBrillo
                )
            }
        }
    }
}
