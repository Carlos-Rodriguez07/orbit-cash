package kinox.orbitcash.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kinox.orbitcash.ui.theme.EstilosTexto
import kinox.orbitcash.ui.theme.GastosTheme
import kinox.orbitcash.ui.theme.LocalTokens

/** Estado de Haze compartido: el fondo y el contenido de las pantallas se registran en él. */
val LocalHaze = staticCompositionLocalOf<HazeState?> { null }

internal val FormaTarjeta = RoundedCornerShape(24.dp)
private val RadioBlur = 24.dp
private val ElevacionPlanaClara = 2.dp
private const val DURACION_LUZ_MS = 500
/** Cuánto queda de la luz a mitad de camino. */
internal const val LUZ_A_MEDIAS = 0.7f
private const val FACTOR_RESPALDO = 1.25f

/** Única decisión sobre el blur: sin Haze disponible o en API < 31 se usa el relleno de respaldo. */
internal fun usarBlurVidrio(hayHaze: Boolean, sdk: Int = Build.VERSION.SDK_INT): Boolean =
    hayHaze && sdk >= Build.VERSION_CODES.S

/** Relleno sin blur: el mismo vidrio con un 25 % más de opacidad. */
internal fun rellenoRespaldo(relleno: Color): Color =
    relleno.copy(alpha = (relleno.alpha * FACTOR_RESPALDO).coerceAtMost(1f))

/** Vidrio de la barra superior cuando el contenido pasa por debajo. Nunca dentro de listas. */
@Composable
internal fun Modifier.materialVidrio(): Modifier {
    val t = LocalTokens.current
    val haze = LocalHaze.current
    val base = if (haze != null && usarBlurVidrio(hayHaze = true)) {
        clipToBounds().hazeEffect(haze) {
            blurRadius = RadioBlur
            backgroundColor = t.fondo
            tints = listOf(HazeTint(t.vidrioRelleno))
            noiseFactor = 0f
        }
    } else {
        background(rellenoRespaldo(t.vidrioRelleno))
    }
    return base.drawBehind {
        val grosor = 1.dp.toPx()
        drawRect(t.divisor, Offset(0f, size.height - grosor), Size(size.width, grosor))
    }
}

/** Nivel 1 · contenido: todo lo que se lee mucho va plano y sin blur. */
@Composable
fun SuperficiePlana(
    modifier: Modifier = Modifier,
    relleno: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
    color: Color = LocalTokens.current.superficiePlana,
    etiquetaClic: String? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val t = LocalTokens.current
    Column(
        modifier = modifier
            .then(
                if (t.esOscuro) {
                    Modifier
                } else {
                    Modifier.shadow(ElevacionPlanaClara, FormaTarjeta, ambientColor = t.sombra, spotColor = t.sombra)
                }
            )
            .clip(FormaTarjeta)
            .background(color)
            .border(1.dp, t.bordePlano, FormaTarjeta)
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClickLabel = etiquetaClic, role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(relleno),
        content = content
    )
}

/** Inicio lo pone en true cuando el dinero no alcanza, para que la luz de todo el fondo cambie. */
val LocalLuzFalta = staticCompositionLocalOf { mutableStateOf(false) }

/** Nivel 0: color sólido con una luz que nace arriba y se apaga hacia abajo. */
@Composable
fun FondoApp(modifier: Modifier = Modifier) {
    val t = LocalTokens.current
    val falta by LocalLuzFalta.current
    val luz by animateColorAsState(if (falta) t.luzFalta else t.luz, tween(DURACION_LUZ_MS), label = "luz")
    Canvas(modifier.fillMaxSize()) {
        drawRect(t.fondo)
        drawElipse(
            Offset(size.width * 0.25f, 0f), size.width * 1.3f, size.height * 0.44f,
            0f to luz, 0.4f to luz.copy(alpha = luz.alpha * LUZ_A_MEDIAS), 1f to luz.copy(alpha = 0f)
        )
    }
}

/** Un degradado radial solo sabe hacer círculos: se dibuja uno y se aplasta. */
private fun DrawScope.drawElipse(centro: Offset, radioX: Float, radioY: Float, vararg paradas: Pair<Float, Color>) {
    if (radioX <= 0f) return
    scale(1f, radioY / radioX, pivot = centro) {
        drawCircle(Brush.radialGradient(*paradas, center = centro, radius = radioX), radioX, centro)
    }
}

/** Raíz de la app: pinta el fondo y comparte el estado de Haze. */
@Composable
fun RaizApp(content: @Composable () -> Unit) {
    val t = LocalTokens.current
    val haze = rememberHazeState()
    val luzFalta = remember { mutableStateOf(false) }
    CompositionLocalProvider(
        LocalHaze provides haze,
        LocalLuzFalta provides luzFalta,
        LocalContentColor provides t.textoPrincipal
    ) {
        Box(Modifier.fillMaxSize()) {
            FondoApp(Modifier.hazeSource(haze, zIndex = -1f))
            content()
        }
    }
}

// ---------- Previews ----------

/** Fondo real con el contenido encima, para las previews de todos los componentes. */
@Composable
internal fun VistaPrevia(content: @Composable ColumnScope.() -> Unit) {
    GastosTheme {
        val t = LocalTokens.current
        Box {
            FondoApp()
            CompositionLocalProvider(LocalContentColor provides t.textoPrincipal) {
                Column(
                    Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    content = content
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewSuperficiePlana() = VistaPrevia {
    SuperficiePlana(Modifier.fillMaxWidth()) {
        Text("Plano · contenido", style = EstilosTexto.cuerpo)
    }
}
