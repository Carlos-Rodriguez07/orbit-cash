package com.carlos.gastosquincena.ui.components

import android.os.Build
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.carlos.gastosquincena.ui.theme.EstilosTexto
import com.carlos.gastosquincena.ui.theme.GastosTheme
import com.carlos.gastosquincena.ui.theme.LocalTokens
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlin.math.max

/** Estado de Haze compartido: el fondo y el contenido de las pantallas se registran en él. */
val LocalHaze = staticCompositionLocalOf<HazeState?> { null }

internal val FormaTarjeta = RoundedCornerShape(24.dp)
private val RadioBlur = 24.dp
private val ElevacionVidrio = 12.dp
private val ElevacionPlanaClara = 2.dp
private const val FACTOR_RESPALDO = 1.25f

/** Única decisión sobre el blur: sin Haze disponible o en API < 31 se usa el relleno de respaldo. */
internal fun usarBlurVidrio(hayHaze: Boolean, sdk: Int = Build.VERSION.SDK_INT): Boolean =
    hayHaze && sdk >= Build.VERSION_CODES.S

/** Relleno sin blur: el mismo vidrio con un 25 % más de opacidad. */
internal fun rellenoRespaldo(relleno: Color): Color =
    relleno.copy(alpha = (relleno.alpha * FACTOR_RESPALDO).coerceAtMost(1f))

/** Material de nivel 2 (DISENO.md §5). Usarlo solo en elementos flotantes, nunca dentro de listas. */
@Composable
internal fun Modifier.materialVidrio(forma: Shape, conSombra: Boolean = true): Modifier {
    val t = LocalTokens.current
    val haze = LocalHaze.current
    val borde = remember(t) { Brush.verticalGradient(listOf(t.vidrioBordeArriba, t.vidrioBordeAbajo)) }
    val base = if (haze != null && usarBlurVidrio(hayHaze = true)) {
        val conElevacion = if (conSombra) {
            shadow(ElevacionVidrio, forma, ambientColor = t.sombra, spotColor = t.sombra)
        } else {
            this
        }
        conElevacion
            .clip(forma)
            .hazeEffect(haze) {
                blurRadius = RadioBlur
                backgroundColor = t.fondo
                tints = listOf(HazeTint(t.vidrioRelleno))
                noiseFactor = 0f
            }
    } else {
        clip(forma).background(rellenoRespaldo(t.vidrioRelleno))
    }
    return base
        .drawBehind {
            drawRect(
                Brush.radialGradient(
                    colors = listOf(t.vidrioBrillo, Color.Transparent),
                    center = Offset.Zero,
                    radius = max(size.width, size.height) * 0.6f
                )
            )
        }
        .border(1.dp, borde, forma)
}

/** Nivel 2 · flotante: tarjeta de resumen y similares. Máximo dos visibles a la vez. */
@Composable
fun SuperficieVidrio(
    modifier: Modifier = Modifier,
    relleno: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .materialVidrio(FormaTarjeta)
            .padding(relleno),
        content = content
    )
}

/** Nivel 1 · contenido: todo lo que se lee mucho va plano y sin blur. */
@Composable
fun SuperficiePlana(
    modifier: Modifier = Modifier,
    relleno: PaddingValues = PaddingValues(20.dp),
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
            .background(t.superficiePlana)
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

/** Nivel 0: color sólido y dos resplandores estáticos en esquinas opuestas. */
@Composable
fun FondoApp(modifier: Modifier = Modifier) {
    val t = LocalTokens.current
    Canvas(modifier.fillMaxSize()) {
        drawRect(t.fondo)
        val radio = size.width * 0.9f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(t.resplandor1, Color.Transparent),
                center = Offset.Zero,
                radius = radio
            ),
            radius = radio,
            center = Offset.Zero
        )
        val esquina = Offset(size.width, size.height)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(t.resplandor2, Color.Transparent),
                center = esquina,
                radius = radio
            ),
            radius = radio,
            center = esquina
        )
    }
}

/** Raíz de la app: pinta el fondo y comparte el estado de Haze. */
@Composable
fun RaizApp(content: @Composable () -> Unit) {
    val t = LocalTokens.current
    val haze = rememberHazeState()
    Box(Modifier.fillMaxSize()) {
        FondoApp(Modifier.hazeSource(haze, zIndex = -1f))
        CompositionLocalProvider(
            LocalHaze provides haze,
            LocalContentColor provides t.textoPrincipal,
            content = content
        )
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
private fun PreviewSuperficieVidrio() = VistaPrevia {
    SuperficieVidrio(Modifier.fillMaxWidth()) {
        Text("Vidrio · flotante", style = EstilosTexto.cuerpo)
    }
}

@PreviewLightDark
@Composable
private fun PreviewSuperficiePlana() = VistaPrevia {
    SuperficiePlana(Modifier.fillMaxWidth()) {
        Text("Plano · contenido", style = EstilosTexto.cuerpo)
    }
}
