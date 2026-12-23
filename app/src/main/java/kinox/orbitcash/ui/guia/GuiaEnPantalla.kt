package kinox.orbitcash.ui.guia

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kinox.orbitcash.domain.Guia
import kinox.orbitcash.domain.ObjetivoGuia
import kinox.orbitcash.domain.PasoGuia
import kinox.orbitcash.ui.components.BotonPrincipal
import kinox.orbitcash.ui.components.BotonTexto
import kinox.orbitcash.ui.components.LocalConteo
import kinox.orbitcash.ui.components.LogoOrbitCash
import kinox.orbitcash.ui.theme.EstilosTexto
import kinox.orbitcash.ui.theme.LocalTokens
import kinox.orbitcash.ui.theme.TokensOscuros
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.launch

private const val ALFA_VELO = 0.88f
private const val DURACION_VELO_MS = 260
private const val DURACION_HUECO_MS = 420
private const val DURACION_TEXTO_MS = 220
private const val ESPERA_FLECHA_MS = 260
private const val DURACION_FLECHA_MS = 520

/** Cuánto debe pasar sin que aparezca nada nuevo para dar la sección por cargada. */
private const val MILIS_EN_CALMA = 350L

/** Entre lo iluminado y el texto: es el largo de la flecha. */
private val LargoFlecha = 72.dp
private val AireDelHueco = 8.dp
private val MargenDelHueco = 6.dp
private val AltoMinimo = 40.dp
private val BordeDelTexto = 32.dp
private const val ALFA_TRAS_TEXTO = 0.8f

/**
 * Oscurece la sección, ilumina una parte a la vez y explica para qué sirve. Espera a que la sección
 * termine de aparecer, así que hasta entonces no dibuja nada.
 */
@Composable
fun GuiaEnPantalla(guia: Guia, estado: EstadoGuia, onTerminar: () -> Unit) {
    val conteo = LocalConteo.current
    val margenes = WindowInsets.safeDrawing
    var pasos by remember { mutableStateOf<List<PasoGuia>>(emptyList()) }
    var indice by rememberSaveable { mutableIntStateOf(0) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val densidad = LocalDensity.current
        val pantalla = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        val altoMinimo = with(densidad) { AltoMinimo.toPx() }

        /** La parte que se ve: lo que tape la barra de abajo no cuenta. */
        fun lugarDe(objetivo: ObjetivoGuia): Rect? {
            val lugar = estado.lugares[objetivo] ?: return null
            val piso = if (objetivo == ObjetivoGuia.BARRA) null else estado.lugares[ObjetivoGuia.BARRA]?.top
            return lugar.copy(bottom = min(lugar.bottom, piso ?: pantalla.height)).takeIf { it.height >= altoMinimo }
        }

        LaunchedEffect(Unit) {
            snapshotFlow { conteo.activo }.first { !it }
            snapshotFlow { estado.lugares.keys.toSet() }.takeWhile { pasos.isEmpty() }.collectLatest {
                delay(MILIS_EN_CALMA)
                pasos = guia.pasos.filter { it.objetivo == null || lugarDe(it.objetivo) != null }
                if (pasos.isEmpty()) return@collectLatest
                indice = indice.coerceAtMost(pasos.lastIndex)
                estado.visible = true
            }
        }
        DisposableEffect(Unit) { onDispose { estado.visible = false } }
        if (pasos.isEmpty()) return@BoxWithConstraints

        fun huecoDe(paso: PasoGuia): Rect? = with(densidad) {
            val lugar = paso.objetivo?.let(::lugarDe)?.inflate(AireDelHueco.toPx()) ?: return null
            val margen = MargenDelHueco.toPx()
            Rect(
                lugar.left.coerceAtLeast(margen), lugar.top.coerceAtLeast(margen),
                lugar.right.coerceAtMost(pantalla.width - margen), lugar.bottom.coerceAtMost(pantalla.height - margen)
            )
        }

        val opacidad = remember { Animatable(0f) }
        val hueco = remember { Animatable(Rect(Offset(pantalla.width / 2, pantalla.height / 2), 0f), Rect.VectorConverter) }
        val destino = huecoDe(pasos[indice])
        LaunchedEffect(Unit) { opacidad.animateTo(1f, tween(DURACION_VELO_MS)) }
        LaunchedEffect(destino) {
            if (destino != null) hueco.animateTo(destino, tween(DURACION_HUECO_MS, easing = FastOutSlowInEasing))
        }

        val alcance = rememberCoroutineScope()
        fun cerrar() {
            alcance.launch {
                opacidad.animateTo(0f, tween(DURACION_VELO_MS))
                onTerminar()
            }
        }
        BackHandler { if (indice > 0) indice-- else cerrar() }

        // El velo es negro en los dos modos, así que lo de encima usa siempre los colores del oscuro.
        CompositionLocalProvider(LocalTokens provides TokensOscuros) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = opacidad.value }
                    // Mientras dura, nada de lo que queda detrás se puede tocar.
                    .pointerInput(Unit) { detectTapGestures { } }
            ) {
                Velo { hueco.value }
                AnimatedContent(
                    targetState = indice,
                    transitionSpec = {
                        fadeIn(tween(DURACION_TEXTO_MS, delayMillis = DURACION_TEXTO_MS)) togetherWith
                            fadeOut(tween(DURACION_TEXTO_MS))
                    },
                    label = "paso"
                ) { numero ->
                    val paso = pasos[numero]
                    Explicacion(
                        paso = paso,
                        numero = numero,
                        total = pasos.size,
                        hueco = huecoDe(paso),
                        arriba = margenes.getTop(densidad),
                        abajo = margenes.getBottom(densidad),
                        onSaltar = ::cerrar,
                        // Un segundo toque mientras el paso se va no debe saltarse el siguiente.
                        onSeguir = { if (numero == indice) if (numero < pasos.lastIndex) indice++ else cerrar() }
                    )
                }
            }
        }
    }
}

@Composable
private fun Velo(hueco: () -> Rect) {
    val t = LocalTokens.current
    val trazo = remember { Path().apply { fillType = PathFillType.EvenOdd } }
    Canvas(Modifier.fillMaxSize()) {
        val lugar = hueco()
        val radio = CornerRadius(min(24.dp.toPx(), lugar.minDimension / 2))
        trazo.rewind()
        trazo.fillType = PathFillType.EvenOdd
        trazo.addRect(Rect(Offset.Zero, size))
        if (!lugar.isEmpty) trazo.addRoundRect(RoundRect(lugar, radio))
        drawPath(trazo, t.fondo.copy(alpha = ALFA_VELO))
        if (!lugar.isEmpty) drawRoundRect(t.acento, lugar.topLeft, lugar.size, radio, Stroke(1.5.dp.toPx()))
    }
}

/** El texto va donde haya más espacio, arriba o abajo de lo iluminado, y una flecha los une. */
@Composable
private fun Explicacion(
    paso: PasoGuia,
    numero: Int,
    total: Int,
    hueco: Rect?,
    arriba: Int,
    abajo: Int,
    onSaltar: () -> Unit,
    onSeguir: () -> Unit
) {
    val t = LocalTokens.current
    var bloque by remember { mutableStateOf(Rect.Zero) }
    val flecha = remember { Animatable(0f) }
    LaunchedEffect(Unit) { flecha.animateTo(1f, tween(DURACION_FLECHA_MS, ESPERA_FLECHA_MS)) }

    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            // Apaga un poco más lo que queda justo detrás del texto, para que se lea limpio.
            val iluminado = hueco ?: Rect.Zero
            clipRect(iluminado.left, iluminado.top, iluminado.right, iluminado.bottom, ClipOp.Difference) {
                val borde = BordeDelTexto.toPx()
                val franja = bloque.inflate(borde)
                val suave = borde * 2 / franja.height
                drawRect(
                    Brush.verticalGradient(
                        0f to t.fondo.copy(alpha = 0f), suave to t.fondo.copy(alpha = ALFA_TRAS_TEXTO),
                        1f - suave to t.fondo.copy(alpha = ALFA_TRAS_TEXTO), 1f to t.fondo.copy(alpha = 0f),
                        startY = franja.top, endY = franja.bottom
                    ),
                    Offset(0f, franja.top), Size(size.width, franja.height)
                )
            }
            if (hueco != null) dibujarFlecha(bloque, hueco, flecha.value, t.acento)
        }
        Column(
            Modifier
                .layout { medible, limites ->
                    val aire = 16.dp.roundToPx()
                    val techo = arriba + aire
                    val piso = limites.maxHeight - abajo - aire
                    val puesto = medible.measure(
                        limites.copy(minWidth = 0, minHeight = 0, maxHeight = (piso - techo).coerceAtLeast(0))
                    )
                    val x = (limites.maxWidth - puesto.width) / 2
                    val y = when {
                        hueco == null -> (limites.maxHeight - puesto.height) / 2
                        hueco.top > limites.maxHeight - hueco.bottom ->
                            (hueco.top - LargoFlecha.toPx()).roundToInt() - puesto.height
                        else -> (hueco.bottom + LargoFlecha.toPx()).roundToInt()
                    }.coerceIn(techo, (piso - puesto.height).coerceAtLeast(techo))
                    bloque = Rect(
                        Offset(x.toFloat(), y.toFloat()), Size(puesto.width.toFloat(), puesto.height.toFloat())
                    )
                    layout(limites.maxWidth, limites.maxHeight) { puesto.place(x, y) }
                }
                .padding(horizontal = 24.dp)
                .widthIn(max = 340.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (paso.conLogo) {
                LogoOrbitCash(Modifier.size(112.dp))
                Spacer(Modifier.height(24.dp))
            }
            Column(
                Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    paso.titulo, style = EstilosTexto.tituloDialogo, color = t.acento, textAlign = TextAlign.Center
                )
                Text(paso.texto, style = EstilosTexto.cuerpo, color = t.textoPrincipal, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(20.dp))
            Avance(numero, total)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                val ultimo = numero == total - 1
                if (!ultimo) BotonTexto("Saltar", onSaltar, color = t.textoSecundario)
                BotonPrincipal(
                    when {
                        ultimo -> "Entendido"
                        paso.conLogo -> "Empezar"
                        else -> "Siguiente"
                    },
                    onSeguir,
                    compacto = true
                )
            }
        }
    }
}

@Composable
private fun Avance(numero: Int, total: Int) {
    if (total == 1) return
    val t = LocalTokens.current
    Row(
        Modifier.semantics { contentDescription = "Paso ${numero + 1} de $total" },
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        repeat(total) { i ->
            Box(Modifier.size(if (i == numero) 20.dp else 6.dp, 6.dp).background(if (i <= numero) t.avance else t.pista, CircleShape))
        }
    }
}

private const val PUNTOS_FLECHA = 60

/** Una línea con un rizo a mitad de camino, que se va dibujando del texto a lo iluminado. */
private fun DrawScope.dibujarFlecha(bloque: Rect, hueco: Rect, avance: Float, color: Color) {
    val haciaArriba = bloque.top >= hueco.bottom
    val aire = 8.dp.toPx()
    val fin = Offset(hueco.center.x, if (haciaArriba) hueco.bottom + aire else hueco.top - aire)
    val lado = fin.x - bloque.center.x
    val inicio = Offset(
        if (abs(lado) < 40.dp.toPx()) fin.x - 44.dp.toPx() else bloque.center.x + lado * 0.35f,
        if (haciaArriba) bloque.top - aire else bloque.bottom + aire
    )
    val alto = abs(fin.y - inicio.y)
    // Si el texto no cupo y quedó pegado a lo iluminado, no hay lugar para la flecha.
    if (avance <= 0f || alto < 24.dp.toPx() || (haciaArriba != (inicio.y > fin.y))) return

    val radio = min(9.dp.toPx(), alto / 5)
    val giro = sign(fin.x - inicio.x)
    fun punto(i: Int): Offset {
        val p = i / PUNTOS_FLECHA.toFloat()
        // Sale de lado y llega de frente a lo iluminado.
        val x = inicio.x + (fin.x - inicio.x) * (1f - (1f - p) * (1f - p))
        val y = inicio.y + (fin.y - inicio.y) * p * (0.4f + 0.6f * p)
        val u = ((p - 0.2f) / 0.5f).coerceIn(0f, 1f)
        val vuelta = u * u * (3f - 2f * u) * 2f * PI.toFloat()
        val vertical = if (haciaArriba) -1f else 1f
        return Offset(x + giro * radio * sin(vuelta), y + vertical * radio * (1f - cos(vuelta)))
    }

    val ultimo = (PUNTOS_FLECHA * avance).toInt().coerceIn(1, PUNTOS_FLECHA)
    val trazo = Path().apply {
        moveTo(inicio.x, inicio.y)
        for (i in 1..ultimo) punto(i).let { lineTo(it.x, it.y) }
    }
    val lapiz = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawPath(trazo, color, style = lapiz)

    val punta = punto(ultimo)
    val antes = punto((ultimo - 3).coerceAtLeast(0))
    val largo = (punta - antes).getDistance()
    if (largo == 0f) return
    val direccion = (punta - antes) / largo * 9.dp.toPx()
    fun ala(grados: Float): Offset {
        val r = grados * PI.toFloat() / 180f
        return punta - Offset(direccion.x * cos(r) - direccion.y * sin(r), direccion.x * sin(r) + direccion.y * cos(r))
    }
    val alas = Path().apply {
        ala(35f).let { moveTo(it.x, it.y) }
        lineTo(punta.x, punta.y)
        ala(-35f).let { lineTo(it.x, it.y) }
    }
    drawPath(alas, color, style = lapiz)
}
