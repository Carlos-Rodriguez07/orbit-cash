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
    /** Tres barras que suben, de izquierda a derecha. */
    val barras: List<Path> by lazy {
        listOf(
            trazo("M285 678V469A24 24 0 0 1 309 445H371A24 24 0 0 1 395 469V633.7Q340 659.2 285 678Z"),
            trazo("M435 614.5V359A24 24 0 0 1 459 335H521A24 24 0 0 1 545 359V554.7Q490 587.3 435 614.5Z"),
            trazo("M585 530.3V249A24 24 0 0 1 609 225H671A24 24 0 0 1 695 249V454.2Q640 495.9 585 530.3Z")
        )
    }

    /** Lo que asoma del planeta por debajo del anillo. */
    val planeta: Path by lazy {
        trazo(
            "M773.1 547.4C763.8 554.7 736.9 576.9 717.5 591.2C698 605.6 677.4 619.9 656.4 633.6" +
            "C635.4 647.3 613.5 660.8 591.5 673.5C569.5 686.2 546.9 698.4 524.5 709.8" +
            "C502.2 721.1 479.5 731.8 457.3 741.5" +
            "C435.1 751.1 402.5 763.3 391.5 767.7A275 275 0 0 0 773.1 547.4Z"
        )
    }
    val anillo: Path by lazy {
        trazo(
            "M800.6 276.4C807.1 275.5 827.6 270.8 839.4 271.2C851.2 271.7 862.3 273.6 871.3 278.9" +
            "C880.3 284.3 889.1 293.2 893.4 303.3C897.8 313.4 898.8 326.7 897.3 339.3" +
            "C895.8 352 891.1 365.4 884.6 379.2C878.1 393.1 869.1 407.4 858.4 422.2" +
            "C847.6 436.9 834.6 452.3 820.1 467.7C805.6 483.1 789 499 771.1 514.7" +
            "C753.3 530.4 733.7 546.4 713.2 561.9C692.7 577.5 670.7 593 648.3 607.9" +
            "C625.8 622.7 602.2 637.3 578.5 651C554.8 664.6 530.4 677.8 506.3 689.8" +
            "C482.2 701.9 457.7 713.2 434 723.1C410.4 733.1 386.7 742.1 364.2 749.7" +
            "C341.7 757.3 319.6 763.7 299 768.6C278.4 773.4 258.6 777 240.4 778.9" +
            "C222.3 780.9 205.4 781.5 190.1 780.2C174.9 778.9 160.9 776.3 149.2 771.2" +
            "C137.5 766.2 126.5 758.7 119.9 749.9C113.4 741.1 110 729 109.9 718.5" +
            "C109.8 708.1 113.7 697.4 119.2 687C124.7 676.6 139.1 661.2 143 656" +
            "C141.5 662 135.1 682 134 691.9C132.9 701.7 134.5 709.6 136.5 715" +
            "C138.5 720.3 141.8 722 146 724.1C150.2 726.3 154.6 727.2 161.9 727.8" +
            "C169.3 728.3 178.8 728.6 190.3 727.4C201.8 726.2 215.7 724.1 230.9 720.6" +
            "C246.2 717.1 263.5 712.3 281.8 706.4C300.1 700.6 320.1 693.4 340.7 685.2" +
            "C361.3 677.1 383.2 667.7 405.2 657.6C427.3 647.5 450.3 636.2 473 624.4" +
            "C495.7 612.6 519 599.9 541.5 586.9C564 573.9 586.7 560.1 608.3 546.3" +
            "C629.8 532.5 651.1 518.2 670.9 504.2C690.7 490.2 709.8 475.9 727.1 462.2" +
            "C744.4 448.4 760.6 434.7 774.9 421.8C789.1 408.9 801.9 396.2 812.5 384.8" +
            "C823.2 373.3 832 362.4 838.8 353C845.6 343.7 850.1 335.3 853.3 328.6" +
            "C856.5 322 857.8 317.7 858.1 313C858.4 308.2 858.6 304.6 854.9 300.2" +
            "C851.3 295.8 845.2 290.4 836.2 286.4C827.1 282.5 806.6 278.1 800.6 276.4Z"
        )
    }

    private fun trazo(datos: String) = PathParser().parsePathString(datos).toPath()
}

/** El símbolo completo, en unidades del lienzo de 1000. */
private fun DrawScope.dibujarSimbolo(pincel: Brush) {
    TrazosLogo.barras.forEach { drawPath(it, pincel) }
    drawPath(TrazosLogo.planeta, pincel)
    drawPath(TrazosLogo.anillo, pincel)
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
            dibujarSimbolo(pincel)
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewLogo() = VistaPrevia { LogoOrbitCash(Modifier.size(136.dp)) }
