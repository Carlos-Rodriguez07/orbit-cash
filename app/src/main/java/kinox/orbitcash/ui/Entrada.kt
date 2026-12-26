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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
private const val DURACION_BARRA_MS = 400
private const val ENTRE_BARRAS_MS = 90
private const val INICIO_NOMBRE_MS = 1_850
private const val DURACION_MS = 2_750
private const val DURACION_APERTURA_MS = 600
private val Apertura = CubicBezierEasing(0.6f, 0f, 0.3f, 1f)
private val Suave = CubicBezierEasing(0.5f, 0f, 0.15f, 1f)
private val Llegada = CubicBezierEasing(0.2f, 0.9f, 0.3f, 1f)

/** Tamaño del planeta al empezar: el mismo de `ic_apertura.xml`, para que siga justo donde lo dejó el sistema. */
private val DpPorUnidad = 0.2.dp

/** Tamaño del logo cuando queda al lado del nombre. */
private val DpPorUnidadEnNombre = 0.084.dp
private const val LETRAS = "OrbitCash"

/**
 * Entrada a pantalla completa: una línea llega desde la izquierda, le da vueltas al planeta hasta formar su
 * anillo, del planeta suben las barras del logo y al lado aparece el nombre. Al final se abre un círculo por
 * el que aparece la app.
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
    // Del centro al inicio del nombre.
    val aNombre = tramo(milis, INICIO_NOMBRE_MS.toFloat(), 480f, Suave)
    val mitadLogo = MITAD_LOGO * DpPorUnidadEnNombre.toPx()
    val separacion = 10.dp.toPx()
    val anchoNombre = mitadLogo * 2 + separacion + letras.size.width
    val planeta = Offset(lerp(center.x, center.x - anchoNombre / 2 + mitadLogo, aNombre), center.y)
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
        // Las mayúsculas miden 33dp: así quedan centradas con el logo.
        val base = planeta.y + 16.5.dp.toPx() - letras.firstBaseline
        dibujarLetras(milis, letras, Offset(planeta.x + mitadLogo + separacion, base))
    }
    if (apertura > 0f) {
        drawCircle(ColoresMarca.lima, radio, planeta, alpha = 1f - apertura, style = Stroke(3.dp.toPx()))
    }
}

/** Suben desde abajo, una tras otra. */
private fun DrawScope.dibujarLetras(milis: Float, letras: TextLayoutResult, lugar: Offset) {
    LETRAS.indices.forEach { i ->
        val avance = tramo(milis, INICIO_NOMBRE_MS + 150f + i * 42f, 380f, Llegada)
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

private val CentroPlaneta = Offset(500f, 515f)
private const val RADIO_PLANETA = 275f
private const val GROSOR_PLANETA = 86f
private const val SEPARACION = 26f
private const val MITAD_LOGO = 395f

private const val PI_F = PI.toFloat()
private fun grados(valor: Float) = valor * PI_F / 180

/** Dónde quedan la punta y la cola para que la línea coincida con el anillo del logo. */
private val PuntaFinal = grados(118f + 360f * 2)
private val LargoFinal = grados(236f)
private const val PUNTA_INICIAL = -4.2f
private const val LARGO_INICIAL = 1.1f

/** Camino de la línea: llega recta, toca la elipse por delante y sigue dando vueltas hacia la derecha. */
private object Orbita {
    private val seno = sin(grados(-30f))
    private val coseno = cos(grados(-30f))
    private const val ANCHO = 430f
    private const val ALTO = 120f

    /** [recorrido] negativo es la parte recta; desde 0, radianes desde el frente. */
    fun punto(recorrido: Float): Offset {
        val x = if (recorrido < 0) recorrido * ANCHO else ANCHO * sin(recorrido)
        val y = if (recorrido < 0) ALTO else ALTO * cos(recorrido)
        return CentroPlaneta + Offset(x * coseno - y * seno, x * seno + y * coseno)
    }

    /** Mitad del grosor de la línea: más ancha al frente, y delgada en las curvas cerradas para que no se quiebre. */
    fun mitadGrosor(recorrido: Float) =
        if (recorrido < 0) 33f else 17f + 16f * cos(recorrido).coerceAtLeast(0f).pow(0.6f)

    /** La del anillo del logo: gruesa al centro y fina en las dos puntas. [lugar] va de 0 en la cola a 1 en la punta. */
    fun mitadGrosorFinal(lugar: Float) = 37f * sin(PI_F * lugar.coerceIn(0f, 1f)).coerceAtLeast(0f).pow(0.8f)

    fun estaDetras(recorrido: Float) = recorrido > 0 && cos(recorrido) < 0
}

private fun DrawScope.dibujarPlanetaConOrbita(milis: Float, trazos: Trazos) {
    // Al detenerse la línea ya tiene la forma del anillo: se cambia por el dibujo exacto del logo.
    if (milis >= DURACION_ORBITA_MS) return dibujarLogoFormandose(milis - DURACION_ORBITA_MS, trazos)
    val vuelo = tramo(milis, 0f, DURACION_ORBITA_MS.toFloat(), CubicBezierEasing(0.25f, 0.35f, 0.35f, 1f))
    val aSuLugar = tramo(vuelo, 0.75f, 0.25f, Suave)
    val punta = lerp(PUNTA_INICIAL, PuntaFinal, vuelo)
    val largo = lerp(LARGO_INICIAL, LargoFinal, tramo(vuelo, 0.35f, 0.65f, Suave))

    trazarLinea(punta - largo, punta, aSuLugar, trazos)
    drawPath(trazos.detras, ColoresMarca.lima)
    drawCircle(ColoresMarca.negro, RADIO_PLANETA + SEPARACION * (1f - aSuLugar), CentroPlaneta)
    dibujarAro(1f)
    dibujarSeparacion(trazos.delante, trazos)
    drawPath(trazos.delante, ColoresMarca.lima)
}

/** El aro se apaga mientras suben las barras, una tras otra, desde detrás del anillo. */
private fun DrawScope.dibujarLogoFormandose(milis: Float, trazos: Trazos) {
    val cambio = tramo(milis, 0f, 320f, LinearEasing)
    if (cambio < 1f) {
        dibujarAro(1f - cambio)
        dibujarSeparacion(TrazosLogo.anillo, trazos)
    }
    drawPath(TrazosLogo.planeta, ColoresMarca.lima, alpha = cambio)
    TrazosLogo.barras.forEachIndexed { i, barra ->
        val subida = tramo(milis, 60f + i * ENTRE_BARRAS_MS, DURACION_BARRA_MS.toFloat(), Llegada)
        val caja = barra.getBounds()
        when {
            subida >= 1f -> drawPath(barra, ColoresMarca.lima)
            // Recortada con su propia forma, para que salga del anillo y no se le ponga encima.
            subida > 0f -> clipPath(barra) {
                drawRoundRect(
                    ColoresMarca.lima, Offset(caja.left, lerp(caja.bottom, caja.top, subida)), caja.size,
                    CornerRadius(RADIO_BARRA)
                )
            }
        }
    }
    drawPath(TrazosLogo.anillo, ColoresMarca.lima)
}

private const val RADIO_BARRA = 24f

private fun DrawScope.dibujarAro(alfa: Float) = drawCircle(
    ColoresMarca.lima, RADIO_PLANETA - GROSOR_PLANETA / 2, CentroPlaneta, alpha = alfa, style = Stroke(GROSOR_PLANETA)
)

/** La separación solo va sobre el planeta: fuera de él cortaría la propia línea en las puntas. */
private fun DrawScope.dibujarSeparacion(linea: Path, trazos: Trazos) = clipPath(trazos.planeta) {
    drawPath(linea, ColoresMarca.negro, style = Stroke(SEPARACION * 2, join = StrokeJoin.Round))
}

private const val PASO_TRAZO = 0.06f

/** Parte la línea en lo que pasa por delante del planeta y lo que pasa por detrás. */
private fun trazarLinea(cola: Float, punta: Float, aSuLugar: Float, trazos: Trazos) {
    val grosor = { recorrido: Float ->
        lerp(Orbita.mitadGrosor(recorrido), Orbita.mitadGrosorFinal((recorrido - cola) / (punta - cola)), aSuLugar)
    }
    trazos.delante.rewind()
    trazos.detras.rewind()
    var desde = cola
    while (desde < punta) {
        // Hasta donde la línea cruza de un lado al otro: a los 90 y a los 270 grados.
        val cruce = if (desde < PI_F / 2) PI_F / 2 else PI_F / 2 + PI_F * (floor((desde - PI_F / 2) / PI_F + 0.001f) + 1)
        val hasta = minOf(cruce, punta)
        val medio = (desde + hasta) / 2
        (if (Orbita.estaDetras(medio)) trazos.detras else trazos.delante).agregarTramo(desde, hasta, grosor)
        desde = hasta
    }
}

/** Contorno de la línea entre dos puntos: va por un borde y regresa por el otro. */
private fun Path.agregarTramo(desde: Float, hasta: Float, grosor: (Float) -> Float) {
    val pasos = ceil((hasta - desde) / PASO_TRAZO).toInt().coerceAtLeast(1)
    for (i in 0..pasos * 2 + 1) {
        val ida = i <= pasos
        val recorrido = lerp(desde, hasta, (if (ida) i else pasos * 2 + 1 - i) / pasos.toFloat())
        val direccion = Orbita.punto(recorrido + 0.01f) - Orbita.punto(recorrido - 0.01f)
        val mitad = grosor(recorrido) * (if (ida) 1f else -1f) / direccion.getDistance()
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
