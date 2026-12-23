package kinox.orbitcash.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kinox.orbitcash.ui.theme.ColoresMarca

/** El símbolo por partes, en un lienzo de 1000 x 1000. Los íconos de `res/drawable` usan los mismos trazos. */
internal object TrazosLogo {
    val centro = Offset(501.5f, 501.5f)
    val satelite = Offset(795f, 284f)
    const val RADIO_SATELITE = 53f

    val planeta: Path by lazy {
        trazo("M273 626A266 266 0 0 1 507 235A266 266 0 0 1 746 394L678 443A180 180 0 0 0 507 321A180 180 0 0 0 353 599Z")
    }
    val planetaAbajo: Path by lazy { trazo("M397 742A266 266 0 0 0 766 562Q588 676 397 742Z") }
    val anillo: Path by lazy {
        trazo(
            "M212 527C150 570 95 625 95 675C95 722 140 747 205 747C330 747 530 668 690 565C790 502 868 440 907 380" +
                "L848 344C800 408 700 474 570 542C410 626 270 680 155 672C160 645 185 612 222 582Z"
        )
    }

    private fun trazo(datos: String) = PathParser().parsePathString(datos).toPath()
}

/** El planeta y su anillo, sin el satélite. Dibuja en unidades del lienzo de 1000. */
internal fun DrawScope.dibujarPlaneta(pincel: Brush, alfa: Float = 1f) {
    drawPath(TrazosLogo.planeta, pincel, alfa)
    drawPath(TrazosLogo.planetaAbajo, pincel, alfa)
    drawPath(TrazosLogo.anillo, pincel, alfa)
}

/** El ícono de la app. Es decorativo: el nombre va escrito al lado. */
@Composable
fun LogoOrbitCash(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        scale(size.minDimension / 1000f, pivot = Offset.Zero) {
            drawRoundRect(
                Brush.linearGradient(
                    0f to ColoresMarca.limaClaro, 0.45f to ColoresMarca.lima, 1f to ColoresMarca.limaProfundo,
                    start = Offset(114f, 18f), end = Offset(886f, 982f)
                ),
                Offset(18f, 18f), Size(964f, 964f), CornerRadius(265f)
            )
            drawRoundRect(
                ColoresMarca.limaClaro, Offset(27f, 27f), Size(946f, 946f), CornerRadius(256f), Stroke(18f), alpha = 0.8f
            )
            val pincel = Brush.verticalGradient(listOf(ColoresMarca.olivaNegro, ColoresMarca.negro), 230f, 770f)
            dibujarPlaneta(pincel)
            drawCircle(pincel, TrazosLogo.RADIO_SATELITE, TrazosLogo.satelite)
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewLogo() = VistaPrevia { LogoOrbitCash(Modifier.size(136.dp)) }
