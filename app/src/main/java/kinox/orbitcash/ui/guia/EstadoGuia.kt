package kinox.orbitcash.ui.guia

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import kinox.orbitcash.domain.Guia
import kinox.orbitcash.domain.ObjetivoGuia

/** Dónde está cada cosa que la guía puede iluminar, y qué guía toca. */
@Stable
class EstadoGuia {
    val lugares = mutableStateMapOf<ObjetivoGuia, Rect>()

    /** La de la sección abierta, si aún no se ha visto. */
    var pendiente by mutableStateOf<Guia?>(null)

    /** Ya está en pantalla, tapando la sección. */
    var visible by mutableStateOf(false)
}

val LocalGuia = staticCompositionLocalOf { EstadoGuia() }

/** Le dice a la guía dónde está este elemento mientras exista. */
@Composable
fun Modifier.objetivoGuia(objetivo: ObjetivoGuia): Modifier {
    val estado = LocalGuia.current
    DisposableEffect(objetivo) { onDispose { estado.lugares.remove(objetivo) } }
    return onGloballyPositioned { estado.lugares[objetivo] = it.boundsInRoot() }
}

/** Vuelve arriba cuando toca una guía: lo que ilumina está al principio de cada sección. */
@Composable
fun LazyListState.subirParaLaGuia(guia: Guia) {
    val toca = LocalGuia.current.pendiente == guia
    LaunchedEffect(toca) { if (toca) scrollToItem(0) }
}
