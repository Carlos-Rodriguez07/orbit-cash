package kinox.orbitcash.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kinox.orbitcash.ui.theme.EstilosTexto
import kinox.orbitcash.ui.theme.LocalTokens

private val AltoBarra = 68.dp
private val TamanoBotonCrear = 50.dp

/** Espacio que la barra ocupa sobre el contenido, sin contar la barra del sistema. */
val EspacioBarraNavegacion = AltoBarra

private val FormaPildora = RoundedCornerShape(percent = 50)
private val AnchoMenu = 272.dp

/** Retraso entre una opción del menú y la siguiente, para que aparezcan en cascada. */
private const val ESCALONADO_MS = 45

/** [etiqueta] se ve debajo del ícono: debe ser corta. */
data class DestinoBarra(val ruta: String, val etiqueta: String, val icono: ImageVector)

data class AccionCrear(val etiqueta: String, val icono: ImageVector, val onClick: () -> Unit)

/**
 * Barra fija: secciones principales a los costados, con su nombre, y un botón + al centro que abre
 * el menú de creación. Las acciones van de arriba hacia abajo; la última queda junto al botón.
 */
@Composable
fun BarraNavegacion(
    izquierda: List<DestinoBarra>,
    derecha: List<DestinoBarra>,
    seleccionada: String?,
    onSeleccionar: (DestinoBarra) -> Unit,
    menuAbierto: Boolean,
    onAlternarMenu: () -> Unit,
    acciones: List<AccionCrear>,
    modifier: Modifier = Modifier
) {
    val t = LocalTokens.current
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        MenuCrear(
            abierto = menuAbierto,
            acciones = acciones,
            onElegir = { accion ->
                onAlternarMenu()
                accion.onClick()
            }
        )
        Spacer(Modifier.height(16.dp))
        Column(Modifier.fillMaxWidth().background(t.fondo)) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(t.divisor))
            Row(
                modifier = Modifier
                    .navigationBarsPadding()
                    .fillMaxWidth()
                    .height(AltoBarra - 1.dp)
                    .padding(horizontal = 8.dp)
                    .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                izquierda.forEach { destino ->
                    ItemBarra(destino, destino.ruta == seleccionada, { onSeleccionar(destino) }, Modifier.weight(1f))
                }
                BotonCrear(
                    abierto = menuAbierto,
                    onClick = onAlternarMenu,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                derecha.forEach { destino ->
                    ItemBarra(destino, destino.ruta == seleccionada, { onSeleccionar(destino) }, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ItemBarra(
    destino: DestinoBarra,
    seleccionado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalTokens.current
    val color by animateColorAsState(if (seleccionado) t.acento else t.textoSecundario, label = "seleccion")
    Column(
        modifier = modifier
            .height(AltoBarra)
            .selectable(
                selected = seleccionado,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 32.dp),
                role = Role.Tab,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
    ) {
        Icon(destino.icono, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
        // Se encoge antes que cortarse: el nombre es lo que explica el ícono.
        BasicText(
            destino.etiqueta,
            style = EstilosTexto.detalle.copy(color = color),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 12.sp)
        )
    }
}

/** Círculo de acento; el + gira hasta convertirse en una × al abrir el menú. */
@Composable
private fun BotonCrear(abierto: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val t = LocalTokens.current
    val interaccion = remember { MutableInteractionSource() }
    val presionado by interaccion.collectIsPressedAsState()
    val escala by animateFloatAsState(
        if (presionado) 0.9f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "presion"
    )
    val giro by animateFloatAsState(
        if (abierto) 135f else 0f,
        spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow),
        label = "giro"
    )
    Box(
        modifier = modifier
            .size(TamanoBotonCrear)
            .graphicsLayer {
                scaleX = escala
                scaleY = escala
            }
            .clip(CircleShape)
            .background(t.acento)
            .clickable(
                interactionSource = interaccion,
                indication = ripple(color = t.sobreAcento),
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Outlined.Add,
            contentDescription = if (abierto) "Cerrar menú" else "Crear",
            tint = t.sobreAcento,
            modifier = Modifier
                .size(28.dp)
                .graphicsLayer { rotationZ = giro }
        )
    }
}

/** Las opciones suben en cascada desde el botón, empezando por la más cercana. */
@Composable
private fun MenuCrear(abierto: Boolean, acciones: List<AccionCrear>, onElegir: (AccionCrear) -> Unit) {
    // Todas las opciones con el mismo ancho, para que la columna se lea como un solo bloque.
    Column(
        modifier = Modifier.width(AnchoMenu),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        acciones.forEachIndexed { i, accion ->
            val retraso = (acciones.lastIndex - i) * ESCALONADO_MS
            AnimatedVisibility(
                visible = abierto,
                enter = fadeIn(tween(200, retraso)) +
                    scaleIn(tween(280, retraso, FastOutSlowInEasing), initialScale = 0.8f) +
                    slideInVertically(tween(280, retraso, FastOutSlowInEasing)) { it },
                exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.9f)
            ) {
                OpcionMenu(accion, onClick = { onElegir(accion) })
            }
        }
    }
}

@Composable
private fun OpcionMenu(accion: AccionCrear, onClick: () -> Unit) {
    val t = LocalTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .materialVidrio(FormaPildora)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(accion.icono, contentDescription = null, tint = t.acento, modifier = Modifier.size(20.dp))
        Text(accion.etiqueta, style = EstilosTexto.cuerpo, color = t.textoPrincipal)
    }
}

/** Oscurece la pantalla detrás del menú; tocarlo lo cierra. */
@Composable
fun VeloMenu(visible: Boolean, onCerrar: () -> Unit) {
    val t = LocalTokens.current
    AnimatedVisibility(visible = visible, enter = fadeIn(tween(220)), exit = fadeOut(tween(180))) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = t.velo))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClickLabel = "Cerrar menú",
                    onClick = onCerrar
                )
        )
    }
}

// ---------- Previews ----------

private val izquierdaEjemplo = listOf(
    DestinoBarra("inicio", "Inicio", Icons.Outlined.Home),
    DestinoBarra("mes", "Mes", Icons.Outlined.BarChart)
)
private val derechaEjemplo = listOf(
    DestinoBarra("metas", "Metas", Icons.Outlined.Savings),
    DestinoBarra("deudas", "Deudas", Icons.Outlined.CreditCard)
)

@PreviewLightDark
@Composable
private fun PreviewBarraNavegacion() = VistaPrevia {
    BarraNavegacion(izquierdaEjemplo, derechaEjemplo, "inicio", {}, false, {}, emptyList())
}

@PreviewLightDark
@Composable
private fun PreviewBarraConMenu() = VistaPrevia {
    BarraNavegacion(
        izquierdaEjemplo, derechaEjemplo, "mes", {}, true, {},
        listOf(
            AccionCrear("Nueva meta", Icons.Outlined.Savings) {},
            AccionCrear("Nuevo gasto o ingreso", Icons.Outlined.Payments) {}
        )
    )
}
