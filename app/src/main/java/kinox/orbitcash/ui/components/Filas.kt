package kinox.orbitcash.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kinox.orbitcash.ui.theme.EstilosTexto
import kinox.orbitcash.ui.theme.LocalTokens
import kinox.orbitcash.ui.theme.Degradados

data class VisualCategoria(val icono: ImageVector)

private val VisualOtros = VisualCategoria(Icons.Outlined.Category)

/** El ícono elegido manda; sin él se usa el de la categoría precargada o el de "Otros". */
fun visualDeCategoria(nombre: String?, icono: String? = null): VisualCategoria =
    icono?.let(::iconoPorClave)?.let { VisualCategoria(it.vector) }
        ?: visualPrecargada(nombre)
        ?: VisualOtros

/** Las categorías se precargan con estos nombres en AppDatabase. */
private fun visualPrecargada(nombre: String?): VisualCategoria? = when (nombre) {
    "Vivienda" -> VisualCategoria(Icons.Outlined.Home)
    "Comida" -> VisualCategoria(Icons.Outlined.Restaurant)
    "Transporte" -> VisualCategoria(Icons.Outlined.DirectionsBus)
    "Servicios" -> VisualCategoria(Icons.Outlined.Bolt)
    "Deudas" -> VisualCategoria(Icons.Outlined.CreditCard)
    "Educación" -> VisualCategoria(Icons.Outlined.School)
    "Entretenimiento" -> VisualCategoria(Icons.Outlined.Movie)
    "Salario" -> VisualCategoria(Icons.Outlined.Payments)
    "Otros ingresos" -> VisualCategoria(Icons.Outlined.AccountBalanceWallet)
    else -> null
}

/** Sangría del divisor: 20 de padding + 24 del ícono + 16 de separación. */
private val SangriaDivisor = 60.dp

@Composable
fun IconoCategoria(visual: VisualCategoria, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(visual.icono, contentDescription = null, tint = LocalTokens.current.icono, modifier = Modifier.size(24.dp))
    }
}

/** Fila de movimiento o pago. Va dentro de una [SuperficiePlana] sin padding. */
@Composable
fun FilaLista(
    visual: VisualCategoria,
    titulo: String,
    modifier: Modifier = Modifier,
    detalle: @Composable () -> Unit,
    final: @Composable RowScope.() -> Unit
) {
    val t = LocalTokens.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconoCategoria(visual)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(titulo, style = EstilosTexto.cuerpo, color = t.textoPrincipal)
            detalle()
        }
        final()
    }
}

@Composable
fun TextoDetalle(texto: String, color: Color = LocalTokens.current.textoSecundario, peso: FontWeight? = null) {
    Text(
        if (LocalCifrasOcultas.current) ocultarCifras(texto) else texto,
        style = EstilosTexto.detalle, color = color, fontWeight = peso
    )
}

@Composable
fun DivisorFila() {
    Box(
        Modifier
            .padding(start = SangriaDivisor)
            .fillMaxWidth()
            .height(1.dp)
            .background(LocalTokens.current.divisor)
    )
}

/**
 * Deslizar a la izquierda pide eliminar y la fila regresa a su sitio: quien la usa la quita de la
 * lista. La acción de accesibilidad cubre a quien no puede hacer el gesto.
 */
@Composable
fun FilaDeslizable(
    etiquetaEliminar: String,
    onEliminar: () -> Unit,
    content: @Composable () -> Unit
) {
    val t = LocalTokens.current
    val estado = rememberSwipeToDismissBoxState(
        confirmValueChange = { valor ->
            if (valor == SwipeToDismissBoxValue.EndToStart) onEliminar()
            false
        }
    )
    SwipeToDismissBox(
        state = estado,
        enableDismissFromStartToEnd = false,
        modifier = Modifier.semantics {
            customActions = listOf(
                CustomAccessibilityAction(etiquetaEliminar) {
                    onEliminar()
                    true
                }
            )
        },
        backgroundContent = {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(Degradados.Borrar.arriba, Degradados.Borrar.abajo)))
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    val color = Degradados.Borrar.texto
                    Icon(Icons.Outlined.DeleteOutline, null, tint = color, modifier = Modifier.size(20.dp))
                    Text("Eliminar", style = EstilosTexto.boton, color = color)
                }
            }
        }
    ) {
        Box(Modifier.background(t.superficiePlana)) {
            content()
        }
    }
}

/** Barra fina de progreso; con [fraccion] mayor que 1 se llena completa. */
@Composable
fun BarraProgreso(fraccion: Float, modifier: Modifier = Modifier, alto: Dp = 6.dp) {
    val visible = fraccion.coerceIn(0f, 1f)
    Box(
        modifier
            .fillMaxWidth()
            .height(alto)
            .clip(CircleShape)
            .background(LocalTokens.current.pista)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(visible, 0f..1f) }
    ) {
        Box(
            Modifier
                .fillMaxWidth(visible)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(LocalTokens.current.avance)
        )
    }
}

/** Pantalla sin datos: qué va aquí, para qué sirve y el botón para empezar. */
@Composable
fun EstadoVacio(
    icono: ImageVector,
    titulo: String,
    texto: String,
    accion: String? = null,
    onAccion: () -> Unit = {},
    modifier: Modifier = Modifier,
    modifierAccion: Modifier = Modifier
) {
    val t = LocalTokens.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
    ) {
        Box(
            Modifier
                .padding(bottom = 8.dp)
                .size(88.dp)
                .background(t.superficiePlana, CircleShape)
                .border(1.dp, t.bordeFuerte, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icono, contentDescription = null, tint = t.acento, modifier = Modifier.size(36.dp))
        }
        Text(
            titulo,
            style = EstilosTexto.cuerpo.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
            color = t.textoPrincipal,
            textAlign = TextAlign.Center
        )
        Text(
            texto,
            style = EstilosTexto.etiqueta.copy(fontWeight = FontWeight.Normal),
            color = t.sobreLuz,
            textAlign = TextAlign.Center
        )
        if (accion != null) {
            BotonPrincipal(accion, onAccion, Modifier.padding(top = 12.dp).then(modifierAccion), compacto = true)
        }
    }
}

/** Fila que abre otra pantalla: ícono, dos líneas, un dato opcional y la flecha. */
@Composable
fun FilaEnlace(
    visual: VisualCategoria,
    titulo: String,
    detalle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    etiquetaClic: String? = null,
    colorDetalle: Color = LocalTokens.current.textoSecundario,
    dato: @Composable () -> Unit = {}
) {
    val t = LocalTokens.current
    Row(
        modifier
            .fillMaxWidth()
            .clickable(onClickLabel = etiquetaClic, role = Role.Button, onClick = onClick)
            .heightIn(min = 72.dp)
            .padding(start = 20.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconoCategoria(visual)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(titulo, style = EstilosTexto.cuerpo, color = t.textoPrincipal)
            TextoDetalle(detalle, color = colorDetalle)
        }
        dato()
        Spacer(Modifier.width(6.dp))
        Icon(
            Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null,
            tint = t.textoSecundario, modifier = Modifier.size(22.dp)
        )
    }
}

// ---------- Previews ----------

@PreviewLightDark
@Composable
private fun PreviewFilas() = VistaPrevia {
    SuperficiePlana(Modifier.fillMaxWidth(), relleno = PaddingValues()) {
        FilaLista(visualDeCategoria("Comida"), "Supermercado", detalle = { TextoDetalle("Comida · lun 9") }) {
            TextoMonto("-$45.20")
        }
        DivisorFila()
        FilaLista(visualDeCategoria("Salario"), "Sueldo", detalle = { TextoDetalle("Salario · lun 9") }) {
            TextoMonto("+$270.00")
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewEstadoVacio() = VistaPrevia {
    EstadoVacio(Icons.AutoMirrored.Outlined.ReceiptLong, "Aún no hay actividad", "Registra tu primer gasto.", "Registrar", {})
}
