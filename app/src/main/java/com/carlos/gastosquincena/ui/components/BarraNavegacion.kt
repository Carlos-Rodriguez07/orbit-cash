package com.carlos.gastosquincena.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.carlos.gastosquincena.ui.theme.EstilosTexto
import com.carlos.gastosquincena.ui.theme.LocalTokens

private val AltoPildora = 64.dp
private val MargenInferior = 12.dp
private val TamanoBotonCrear = 60.dp

/** Cuánto sube el botón + por encima de la barra. */
private val SalienteBoton = 18.dp

/** Espacio que la barra ocupa sobre el contenido, sin contar la barra del sistema. */
val EspacioBarraNavegacion = AltoPildora + MargenInferior + SalienteBoton

private val FormaPildora = RoundedCornerShape(percent = 50)
private val AnchoMenu = 272.dp
private const val ALFA_INDICADOR = 0.15f

/** Retraso entre una opción del menú y la siguiente, para que aparezcan en cascada. */
private const val ESCALONADO_MS = 45

data class DestinoBarra(val ruta: String, val etiqueta: String, val icono: ImageVector)

data class AccionCrear(val etiqueta: String, val icono: ImageVector, val onClick: () -> Unit)

/**
 * Píldora de vidrio flotante: secciones principales a los costados y un botón + al centro que abre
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
    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = MargenInferior),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        MenuCrear(
            abierto = menuAbierto,
            acciones = acciones,
            onElegir = { accion ->
                onAlternarMenu()
                accion.onClick()
            }
        )
        Spacer(Modifier.height(SalienteBoton + 12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(AltoPildora)
                    .materialVidrio(FormaPildora)
                    .padding(horizontal = 8.dp)
                    .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                izquierda.forEach { destino ->
                    ItemBarra(destino, destino.ruta == seleccionada, { onSeleccionar(destino) }, Modifier.weight(1f))
                }
                Spacer(Modifier.width(TamanoBotonCrear + 16.dp))
                derecha.forEach { destino ->
                    ItemBarra(destino, destino.ruta == seleccionada, { onSeleccionar(destino) }, Modifier.weight(1f))
                }
            }
            BotonCrear(
                abierto = menuAbierto,
                onClick = onAlternarMenu,
                modifier = Modifier.offset(y = -SalienteBoton)
            )
        }
    }
}

/** El indicador aparece con un rebote suave y el ícono crece un poco al seleccionarse. */
@Composable
private fun ItemBarra(
    destino: DestinoBarra,
    seleccionado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalTokens.current
    val progreso by animateFloatAsState(
        targetValue = if (seleccionado) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "seleccion"
    )
    val visible = progreso.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .height(AltoPildora)
            .selectable(
                selected = seleccionado,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 28.dp),
                role = Role.Tab,
                onClick = onClick
            )
            .semantics { contentDescription = destino.etiqueta },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(width = 52.dp, height = 40.dp)
                .graphicsLayer {
                    scaleX = 0.6f + 0.4f * progreso
                    scaleY = 0.6f + 0.4f * progreso
                    alpha = visible
                }
                .background(t.acento.copy(alpha = ALFA_INDICADOR), CircleShape)
        )
        Icon(
            destino.icono,
            contentDescription = null,
            tint = lerp(t.textoSecundario, t.acento, visible),
            modifier = Modifier
                .size(24.dp)
                .graphicsLayer {
                    scaleX = 1f + 0.12f * progreso
                    scaleY = 1f + 0.12f * progreso
                }
        )
    }
}

/** Círculo de acento con brillo; el + gira hasta convertirse en una × al abrir el menú. */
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
            .shadow(16.dp, CircleShape, ambientColor = t.acento, spotColor = t.acento)
            .clip(CircleShape)
            .background(t.acento)
            .border(1.dp, Brush.verticalGradient(listOf(t.vidrioBordeArriba, Color.Transparent)), CircleShape)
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
                .size(30.dp)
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
