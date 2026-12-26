package kinox.orbitcash.ui.components

import android.graphics.Paint
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kinox.orbitcash.domain.ObjetivoGuia
import kinox.orbitcash.ui.guia.objetivoGuia
import kinox.orbitcash.ui.theme.EstilosTexto
import kinox.orbitcash.ui.theme.LocalTokens
import kinox.orbitcash.ui.theme.TokensColor
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/** Lo que hay encima del cuerpo: el círculo asoma 26 y el resto es el desvanecido del contenido. */
private val AltoSobreCuerpo = 40.dp
private val AltoCuerpo = 64.dp
private val AsomaCirculo = 26.dp
private val TamanoCirculo = 56.dp
private val MargenLateral = 20.dp

/** Espacio que la barra ocupa sobre el contenido, sin contar la barra del sistema. */
val EspacioBarraNavegacion = AltoCuerpo + AsomaCirculo

private const val DURACION_MS = 340
private const val DURACION_NOMBRE_MS = 240
private val Deslizamiento = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)

/** [etiqueta] se ve debajo del ícono: debe ser corta. */
data class DestinoBarra(val ruta: String, val etiqueta: String, val icono: ImageVector)

/** Dónde va el círculo, contado en secciones, y entre qué dos íconos está cambiando. */
@Stable
private class EstadoBarra(inicial: Int) {
    val posicion = Animatable(inicial.toFloat())
    var destino by mutableIntStateOf(inicial)
        private set
    var anterior by mutableIntStateOf(inicial)
        private set
    private var origen by mutableFloatStateOf(inicial.toFloat())

    /** De 0 al salir a 1 al llegar. */
    val avance: Float
        get() = if (destino.toFloat() == origen) 1f else (posicion.value - origen) / (destino - origen)

    suspend fun mover(indice: Int) {
        if (indice == destino) return
        anterior = destino
        origen = posicion.value
        destino = indice
        posicion.animateTo(indice.toFloat(), tween(DURACION_MS, easing = Deslizamiento))
        anterior = indice
        origen = indice.toFloat()
    }
}

/**
 * Barra fija de las secciones principales. La elegida va en un círculo que asoma por una muesca, y
 * los dos se deslizan juntos al cambiar de sección.
 */
@Composable
fun BarraNavegacion(
    destinos: List<DestinoBarra>,
    seleccionada: Int,
    onSeleccionar: (DestinoBarra) -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalTokens.current
    val estado = remember { EstadoBarra(seleccionada) }
    LaunchedEffect(seleccionada) { estado.mover(seleccionada) }
    val sistema = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(AltoSobreCuerpo + AltoCuerpo + sistema)
            .background(Brush.verticalGradient(0f to t.fondo.copy(alpha = 0f), 0.46f to t.fondo))
    ) {
        val paso = (maxWidth - MargenLateral * 2) / destinos.size
        FormaBarra(estado, destinos.size, t, Modifier.matchParentSize())
        Box(
            Modifier
                .matchParentSize()
                .padding(top = AltoSobreCuerpo - AsomaCirculo)
                .objetivoGuia(ObjetivoGuia.BARRA)
        )
        Row(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = AltoSobreCuerpo)
                .fillMaxWidth()
                .height(AltoCuerpo)
                // Un toque entre dos secciones no debe llegar a la lista que queda detrás.
                .pointerInput(Unit) { detectTapGestures { } }
                .padding(horizontal = MargenLateral)
                .selectableGroup()
        ) {
            destinos.forEachIndexed { i, destino ->
                ItemBarra(
                    destino, i == seleccionada, i, estado, onClick = { onSeleccionar(destino) }, Modifier.weight(1f)
                )
            }
        }
        Box(
            Modifier
                .offset {
                    val centro = MargenLateral.toPx() + paso.toPx() * (estado.posicion.value + 0.5f)
                    IntOffset(
                        (centro - TamanoCirculo.toPx() / 2).roundToInt(),
                        (AltoSobreCuerpo - AsomaCirculo).roundToPx()
                    )
                }
                .size(TamanoCirculo),
            contentAlignment = Alignment.Center
        ) {
            IconoCirculo(destinos[estado.anterior].icono) { 1f - estado.avance * 1.6f }
            IconoCirculo(destinos[estado.destino].icono) { estado.avance * 1.6f - 0.6f }
        }
    }
}

@Composable
private fun IconoCirculo(icono: ImageVector, alfa: () -> Float) {
    Icon(
        icono,
        contentDescription = null,
        tint = LocalTokens.current.acento,
        modifier = Modifier
            .size(24.dp)
            .graphicsLayer { alpha = alfa().coerceIn(0f, 1f) }
    )
}

@Composable
private fun FormaBarra(estado: EstadoBarra, secciones: Int, t: TokensColor, modifier: Modifier) {
    val trazo = remember { Path() }
    val pincel = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    Canvas(modifier) {
        val margen = MargenLateral.toPx()
        val paso = (size.width - margen * 2) / secciones
        val x = margen + paso * (estado.posicion.value + 0.5f)
        // En pantallas angostas la muesca llega casi al borde: la esquina se achica para no cruzarla.
        val esquina = min(18.dp.toPx(), margen + paso / 2 - 44.3.dp.toPx()).coerceAtLeast(0f)
        trazo.barraConMuesca(this, x, esquina)
        val centro = Offset(x, (AltoSobreCuerpo - AsomaCirculo + TamanoCirculo / 2).toPx())
        val radio = TamanoCirculo.toPx() / 2
        val borde = Stroke(1.dp.toPx())
        val lienzo = drawContext.canvas.nativeCanvas

        pincel.color = t.superficieElevada.toArgb()
        pincel.setShadowLayer(12.dp.toPx(), 0f, -4.dp.toPx(), t.sombra.toArgb())
        lienzo.drawPath(trazo.asAndroidPath(), pincel)
        drawPath(trazo, t.bordePlano, style = borde)
        pincel.setShadowLayer(14.dp.toPx(), 0f, 4.dp.toPx(), t.sombra.toArgb())
        lienzo.drawCircle(centro.x, centro.y, radio, pincel)
        drawCircle(t.bordePlano, radio, centro, style = borde)
    }
}

/** La muesca es un arco de 35 alrededor del círculo, unido al borde por dos curvas de 10. */
private fun Path.barraConMuesca(densidad: DrawScope, x: Float, esquina: Float) = with(densidad) {
    fun d(valor: Float) = valor.dp.toPx()
    fun circulo(cx: Float, cy: Float, radio: Float) = Rect(Offset(cx, cy), radio)
    val arriba = AltoSobreCuerpo.toPx()
    val bajoBorde = d(1f) // El borde de abajo y los lados quedan fuera de la pantalla.
    reset()
    moveTo(-bajoBorde, size.height + bajoBorde)
    lineTo(-bajoBorde, arriba + esquina)
    if (esquina > 0f) arcTo(circulo(esquina - bajoBorde, arriba + esquina, esquina), 180f, 90f, false)
    arcTo(circulo(x - d(44.3f), arriba + d(10f), d(10f)), -90f, 79.7f, false)
    arcTo(circulo(x, arriba + d(2f), d(35f)), 169.8f, -159.6f, false)
    arcTo(circulo(x + d(44.3f), arriba + d(10f), d(10f)), 190.3f, 79.7f, false)
    val derecha = size.width + bajoBorde
    if (esquina > 0f) arcTo(circulo(derecha - esquina, arriba + esquina, esquina), 270f, 90f, false)
    lineTo(derecha, size.height + bajoBorde)
    close()
}

@Composable
private fun ItemBarra(
    destino: DestinoBarra,
    seleccionado: Boolean,
    indice: Int,
    estado: EstadoBarra,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalTokens.current
    val color by animateColorAsState(
        if (seleccionado) t.acento else t.textoSecundario, tween(DURACION_NOMBRE_MS), label = "nombre"
    )
    val escala by animateFloatAsState(if (seleccionado) 13f / 12f else 1f, tween(DURACION_NOMBRE_MS), label = "tamaño")
    Box(
        modifier
            .fillMaxHeight()
            .selectable(
                selected = seleccionado,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 36.dp),
                role = Role.Tab,
                onClick = onClick
            )
    ) {
        // El ancho de la sección es el paso entre una y otra: así se sabe qué tan cerca pasa el círculo.
        Box(
            Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val distancia = abs(indice - estado.posicion.value) * size.width
                    val visible = ((distancia - 34.dp.toPx()) / 34.dp.toPx()).coerceIn(0f, 1f)
                    alpha = visible
                    translationY = (1f - visible) * 8.dp.toPx()
                }
                .padding(top = 14.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Icon(destino.icono, contentDescription = null, tint = t.textoSecundario, modifier = Modifier.size(24.dp))
        }
        // Se encoge antes que cortarse: el nombre es lo que explica el ícono.
        BasicText(
            destino.etiqueta,
            style = EstilosTexto.detalle.copy(
                color = color,
                fontWeight = if (seleccionado) FontWeight.SemiBold else FontWeight.Medium,
                textAlign = TextAlign.Center
            ),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 12.sp),
            modifier = Modifier
                .padding(top = 41.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = escala
                    scaleY = escala
                }
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewBarraNavegacion() = VistaPrevia {
    val destinos = listOf(
        DestinoBarra("inicio", "Inicio", Icons.Outlined.Home),
        DestinoBarra("mes", "Resumen", Icons.Outlined.BarChart),
        DestinoBarra("metas", "Metas", Icons.Outlined.Savings),
        DestinoBarra("pagos", "Pagos", Icons.Outlined.CreditCard)
    )
    destinos.indices.forEach { BarraNavegacion(destinos, it, {}) }
}
