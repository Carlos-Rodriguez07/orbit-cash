package kinox.orbitcash.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import kinox.orbitcash.ui.components.TrazosLogo
import kinox.orbitcash.ui.components.dibujarPlaneta
import kinox.orbitcash.ui.theme.ColoresMarca
import kinox.orbitcash.ui.theme.EstilosTexto
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private const val DURACION_ORBITA_MS = 1_450
private const val INICIO_NOMBRE_MS = 1_400
private const val DURACION_MS = 2_350
private const val DURACION_APERTURA_MS = 600
private val Apertura = CubicBezierEasing(0.6f, 0f, 0.3f, 1f)
private val Suave = CubicBezierEasing(0.5f, 0f, 0.15f, 1f)
private val Llegada = CubicBezierEasing(0.2f, 0.9f, 0.3f, 1f)

/** Tamaño del planeta al empezar: el mismo de `ic_apertura.xml`, para que siga justo donde lo dejó el sistema. */
private val DpPorUnidad = 0.2.dp

/** Tamaño del planeta cuando pasa a ser la "O" del nombre. */
private val DpPorUnidadEnNombre = 0.084.dp
private const val LETRAS = "rbitCash"

/**
 * Entrada a pantalla completa: una línea llega desde la izquierda, le da vueltas al planeta hasta formar su
 * anillo, y el planeta se vuelve la "O" de OrbitCash. Al final se abre un círculo por el que aparece la app.
 * Un toque la adelanta. Con las animaciones del sistema apagadas termina al instante.
 */
@Composable
fun Entrada(
    /** El círculo empieza a abrirse: ya se ve la pantalla de abajo. */
    onAbrir: () -> Unit,
    onTerminar: () -> Unit
) {
    val tiempo = remember { Animatable(0f) }
    val apertura = remember { Animatable(0f) }
    val toque = remember { CompletableDeferred<Unit>() }
    val abrir by rememberUpdatedState(onAbrir)
    val terminar by rememberUpdatedState(onTerminar)
    LaunchedEffect(Unit) {
        // La pantalla de abajo se arma en el primer cuadro: se espera a que pase para no saltarse el inicio.
        repeat(2) { withFrameNanos { } }
        coroutineScope {
            val vuelta = launch {
                tiempo.animateTo(DURACION_MS.toFloat(), tween(DURACION_MS, easing = LinearEasing))
            }
            val adelanto = launch {
                toque.await()
                vuelta.cancel()
            }
            vuelta.join()
            adelanto.cancel()
        }
        abrir()
        apertura.animateTo(1f, tween(DURACION_APERTURA_MS, easing = Apertura))
        terminar()
    }
    val letras = medirLetras()
    val trazos = remember { Trazos() }
    Canvas(
        Modifier
            .fillMaxSize()
            // También evita que se toque lo que aún no se ve.
            .pointerInput(Unit) { detectTapGestures { toque.complete(Unit) } }
    ) {
        dibujarEntrada(tiempo.value, apertura.value, letras, trazos)
    }
}

/** Es parte del logo: mide lo mismo aunque el sistema tenga la letra grande. */
@Composable
private fun medirLetras(): TextLayoutResult {
    val medidor = rememberTextMeasurer()
    val escalaLetra = LocalDensity.current.fontScale
    return remember(medidor, escalaLetra) {
        medidor.measure(LETRAS, EstilosTexto.montoGrande.copy(fontSize = (46 / escalaLetra).sp, letterSpacing = (-0.5f / escalaLetra).sp))
    }
}

/** Se reutilizan en cada cuadro. */
private class Trazos {
    val hueco = Path()
    val delante = Path()
    val detras = Path()
    val planeta = Path().apply { addOval(Rect(CentroPlaneta, RADIO_PLANETA + 2f)) }
}

/** Avance de 0 a 1 de algo que empieza en [inicio] y dura [duracion]. */
private fun tramo(milis: Float, inicio: Float, duracion: Float, curva: Easing) =
    curva.transform(((milis - inicio) / duracion).coerceIn(0f, 1f))

private fun DrawScope.dibujarEntrada(milis: Float, apertura: Float, letras: TextLayoutResult, trazos: Trazos) {
    // De planeta en el centro a "O" al inicio del nombre.
    val aNombre = tramo(milis, INICIO_NOMBRE_MS.toFloat(), 480f, Suave)
    val radioO = RADIO_PLANETA * DpPorUnidadEnNombre.toPx()
    val separacion = 4.dp.toPx()
    val anchoNombre = radioO * 2 + separacion + letras.size.width
    val planeta = Offset(lerp(center.x, center.x - anchoNombre / 2 + radioO, aNombre), center.y)
    val escala = lerp(DpPorUnidad.toPx(), DpPorUnidadEnNombre.toPx(), aNombre)

    val radio = apertura * hypot(max(planeta.x, size.width - planeta.x), size.height / 2)
    trazos.hueco.rewind()
    trazos.hueco.addOval(Rect(planeta, radio))
    clipPath(trazos.hueco, ClipOp.Difference) {
        drawRect(ColoresMarca.negro)
        withTransform({
            translate(planeta.x, planeta.y)
            scale(escala, escala, Offset.Zero)
            translate(-CentroPlaneta.x, -CentroPlaneta.y)
        }) { dibujarPlanetaConOrbita(milis, trazos) }
        val base = planeta.y + radioO - letras.firstBaseline
        dibujarLetras(milis, letras, Offset(planeta.x + radioO + separacion, base))
    }
    if (apertura > 0f) {
        drawCircle(ColoresMarca.lima, radio, planeta, alpha = 1f - apertura, style = Stroke(3.dp.toPx()))
    }
}

/** Suben desde abajo, una tras otra. */
private fun DrawScope.dibujarLetras(milis: Float, letras: TextLayoutResult, lugar: Offset) {
    LETRAS.indices.forEach { i ->
        val avance = tramo(milis, INICIO_NOMBRE_MS + 170f + i * 45f, 380f, Llegada)
        if (avance == 0f) return@forEach
        val caja = letras.getBoundingBox(i)
        val y = lugar.y + (1f - avance) * 30.dp.toPx()
        // Se dibuja el nombre completo recortado a su letra, para conservar la separación entre ellas.
        withTransform({
            clipRect(lugar.x + caja.left, y + caja.top, lugar.x + caja.right, y + caja.bottom)
        }) { drawText(letras, Color.White, Offset(lugar.x, y), alpha = avance) }
    }
}

// ---------- Planeta y órbita, en unidades del lienzo de 1000 del logo ----------

private val CentroPlaneta = Offset(507f, 501f)
private const val RADIO_PLANETA = 266f
private const val GROSOR_PLANETA = 86f
private const val SEPARACION = 32f
private const val RADIO_LOGO = 500f
private val PincelLima = SolidColor(ColoresMarca.lima)

private const val PI_F = PI.toFloat()
private fun grados(valor: Float) = valor * PI_F / 180

/** Dónde quedan la punta, la cola y el satélite para que la línea coincida con el anillo del logo. */
private val PuntaFinal = grados(90f + 10f + 360f * 2)
private val LargoFinal = grados(215f)
private const val PUNTA_INICIAL = -4.2f
private const val LARGO_INICIAL = 1.1f
private val SateliteFinal = grados(90f + 34.35f + 360f * 2)

/** Camino de la línea: llega recta, toca la elipse por delante y sigue dando vueltas hacia la derecha. */
private object Orbita {
    private val centro = Offset(507f, 520f)
    private val seno = sin(grados(-21.8f))
    private val coseno = cos(grados(-21.8f))
    const val ANCHO = 412f
    const val ALTO = 92f

    /** [recorrido] negativo es la parte recta; desde 0, radianes desde el frente. */
    fun punto(recorrido: Float, ancho: Float = ANCHO, alto: Float = ALTO): Offset {
        val x = if (recorrido < 0) recorrido * ancho else ancho * sin(recorrido)
        val y = if (recorrido < 0) alto else alto * cos(recorrido)
        return centro + Offset(x * coseno - y * seno, x * seno + y * coseno)
    }

    /** Mitad del grosor de la línea: más ancha al frente, y delgada en las curvas cerradas para que no se quiebre. */
    fun mitadGrosor(recorrido: Float) =
        if (recorrido < 0) 33f else 17f + 16f * cos(recorrido).coerceAtLeast(0f).pow(0.6f)

    fun estaDetras(recorrido: Float) = recorrido > 0 && cos(recorrido) < 0
}

private fun DrawScope.dibujarPlanetaConOrbita(milis: Float, trazos: Trazos) {
    val vuelo = tramo(milis, 0f, DURACION_ORBITA_MS.toFloat(), CubicBezierEasing(0.25f, 0.35f, 0.35f, 1f))
    // Al detenerse la línea ya tiene la forma del anillo: se cambia por el dibujo exacto del logo.
    val alLogo = tramo(milis, DURACION_ORBITA_MS - 120f, 120f, LinearEasing)
    val aSuLugar = tramo(vuelo, 0.75f, 0.25f, Suave)
    val punta = lerp(PUNTA_INICIAL, PuntaFinal, vuelo)
    val largo = lerp(LARGO_INICIAL, LargoFinal, tramo(vuelo, 0.35f, 0.65f, Suave))
    val satelite = lerp(PUNTA_INICIAL + 0.25f, SateliteFinal, vuelo)
    val lugarSatelite = Orbita.punto(satelite, lerp(Orbita.ANCHO, 430f, aSuLugar), lerp(Orbita.ALTO, 198.5f, aSuLugar))

    if (alLogo < 1f) {
        trazarLinea(punta - largo, punta, trazos)
        drawPath(trazos.detras, ColoresMarca.lima)
        if (Orbita.estaDetras(satelite)) drawCircle(ColoresMarca.lima, TrazosLogo.RADIO_SATELITE, lugarSatelite)
        drawCircle(ColoresMarca.negro, RADIO_PLANETA + SEPARACION * (1f - aSuLugar), CentroPlaneta)
        drawCircle(
            ColoresMarca.lima, RADIO_PLANETA - GROSOR_PLANETA / 2, CentroPlaneta, style = Stroke(GROSOR_PLANETA)
        )
        // La separación solo va sobre el planeta: fuera de él cortaría la propia línea en las puntas.
        clipPath(trazos.planeta) {
            drawPath(trazos.delante, ColoresMarca.negro, style = Stroke(SEPARACION * 2, join = StrokeJoin.Round))
        }
        drawPath(trazos.delante, ColoresMarca.lima)
    }
    if (alLogo > 0f) {
        // En una capa, para que el cambio no se oscurezca a la mitad.
        drawContext.canvas.saveLayer(Rect(CentroPlaneta, RADIO_LOGO), Paint().apply { alpha = alLogo })
        drawCircle(ColoresMarca.negro, RADIO_LOGO, CentroPlaneta)
        dibujarPlaneta(PincelLima)
        drawContext.canvas.restore()
    }
    if (!Orbita.estaDetras(satelite) || alLogo > 0f || aSuLugar > 0f) {
        drawCircle(ColoresMarca.lima, TrazosLogo.RADIO_SATELITE, lugarSatelite)
    }
}

private const val PASO_TRAZO = 0.06f

/** Parte la línea en lo que pasa por delante del planeta y lo que pasa por detrás. */
private fun trazarLinea(cola: Float, punta: Float, trazos: Trazos) {
    trazos.delante.rewind()
    trazos.detras.rewind()
    var desde = cola
    while (desde < punta) {
        // Hasta donde la línea cruza de un lado al otro: a los 90 y a los 270 grados.
        val cruce = if (desde < PI_F / 2) PI_F / 2 else PI_F / 2 + PI_F * (floor((desde - PI_F / 2) / PI_F + 0.001f) + 1)
        val hasta = minOf(cruce, punta)
        val medio = (desde + hasta) / 2
        (if (Orbita.estaDetras(medio)) trazos.detras else trazos.delante).agregarTramo(desde, hasta)
        desde = hasta
    }
}

/** Contorno de la línea entre dos puntos: va por un borde y regresa por el otro. */
private fun Path.agregarTramo(desde: Float, hasta: Float) {
    val pasos = ceil((hasta - desde) / PASO_TRAZO).toInt().coerceAtLeast(1)
    for (i in 0..pasos * 2 + 1) {
        val ida = i <= pasos
        val recorrido = lerp(desde, hasta, (if (ida) i else pasos * 2 + 1 - i) / pasos.toFloat())
        val direccion = Orbita.punto(recorrido + 0.01f) - Orbita.punto(recorrido - 0.01f)
        val mitad = Orbita.mitadGrosor(recorrido) * (if (ida) 1f else -1f) / direccion.getDistance()
        val borde = Orbita.punto(recorrido) + Offset(-direccion.y, direccion.x) * mitad
        if (i == 0) moveTo(borde.x, borde.y) else lineTo(borde.x, borde.y)
    }
    close()
}

@Preview(widthDp = 384, heightDp = 832)
@Composable
private fun PreviewEntradaEnOrbita() = VistaEntrada(500f)

@Preview(widthDp = 384, heightDp = 832)
@Composable
private fun PreviewEntradaNombre() = VistaEntrada(DURACION_MS.toFloat())

@Composable
private fun VistaEntrada(milis: Float) {
    val letras = medirLetras()
    Canvas(Modifier.fillMaxSize()) { dibujarEntrada(milis, 0f, letras, Trazos()) }
}
