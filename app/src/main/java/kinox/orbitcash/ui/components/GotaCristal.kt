package kinox.orbitcash.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kinox.orbitcash.ui.theme.LocalTokens

/**
 * Círculo en relieve, como una gota sobre la tarjeta. La luz viene de arriba a la izquierda:
 * sombra suave abajo, borde iluminado arriba y un reflejo pequeño. Son solo degradados, sin blur,
 * para que las listas largas no se traben.
 */
fun Modifier.gotaCristal(): Modifier = composed {
    val t = LocalTokens.current
    drawWithCache {
        val radio = size.minDimension / 2
        val centro = Offset(size.width / 2, size.height / 2)
        val esquinaLuz = centro - Offset(radio, radio) * 0.7f
        val esquinaSombra = centro + Offset(radio, radio) * 0.7f
        val borde = 1.2.dp.toPx()

        val centroSombra = centro + Offset(1.5.dp.toPx(), 3.dp.toPx())
        val radioSombra = radio * 1.28f
        val sombra = Brush.radialGradient(
            0.65f to t.gotaSombra,
            1f to t.gotaSombra.copy(alpha = 0f),
            center = centroSombra,
            radius = radioSombra
        )
        val cuerpo = Brush.linearGradient(listOf(t.gotaClara, t.gotaOscura), esquinaLuz, esquinaSombra)
        // Oscurece el borde de abajo por dentro: es lo que da el volumen.
        val volumen = Brush.radialGradient(
            0.72f to Color.Transparent,
            1f to t.gotaSombra.copy(alpha = t.gotaSombra.alpha * 0.55f),
            center = centro - Offset(radio, radio) * 0.16f,
            radius = radio * 1.22f
        )
        val filo = Brush.linearGradient(
            listOf(t.gotaLuz, t.gotaLuz.copy(alpha = t.gotaLuz.alpha * 0.15f)),
            esquinaLuz,
            esquinaSombra
        )
        val tamanoReflejo = Size(radio * 1.15f, radio * 0.6f)
        val origenReflejo = Offset(centro.x - tamanoReflejo.width / 2, centro.y - radio * 0.88f)
        val reflejo = Brush.verticalGradient(
            listOf(t.gotaLuz.copy(alpha = t.gotaLuz.alpha * 0.35f), t.gotaLuz.copy(alpha = 0f)),
            startY = origenReflejo.y,
            endY = origenReflejo.y + tamanoReflejo.height
        )
        onDrawBehind {
            drawCircle(sombra, radioSombra, centroSombra)
            drawCircle(cuerpo, radio, centro)
            drawCircle(volumen, radio, centro)
            drawOval(reflejo, origenReflejo, tamanoReflejo)
            drawCircle(filo, radio - borde / 2, centro, style = Stroke(borde))
        }
    }
}
