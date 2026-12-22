package com.carlos.gastosquincena.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.carlos.gastosquincena.ui.theme.ColoresCategoria
import com.carlos.gastosquincena.ui.theme.EstilosTexto
import com.carlos.gastosquincena.ui.theme.LocalTokens

data class VisualCategoria(val icono: ImageVector, val color: Color)

private val VisualOtros = VisualCategoria(Icons.Outlined.Category, ColoresCategoria.Otros)

/** Colores para las categorías creadas por el usuario. */
private val ColoresPersonalizados = listOf(
    ColoresCategoria.Vivienda,
    ColoresCategoria.Comida,
    ColoresCategoria.Transporte,
    ColoresCategoria.Servicios,
    ColoresCategoria.Educacion,
    ColoresCategoria.Entretenimiento,
    ColoresCategoria.OtrosIngresos
)

/** El ícono elegido manda; sin él se usa el de la categoría precargada o el de "Otros". */
fun visualDeCategoria(nombre: String?, icono: String? = null): VisualCategoria {
    val elegido = icono?.let(::iconoPorClave) ?: return visualPrecargada(nombre) ?: VisualOtros
    val color = visualPrecargada(nombre)?.color
        ?: ColoresPersonalizados[Math.floorMod(elegido.clave.hashCode(), ColoresPersonalizados.size)]
    return VisualCategoria(elegido.vector, color)
}

/** Las categorías se precargan con estos nombres en AppDatabase. */
private fun visualPrecargada(nombre: String?): VisualCategoria? = when (nombre) {
    "Vivienda" -> VisualCategoria(Icons.Outlined.Home, ColoresCategoria.Vivienda)
    "Comida" -> VisualCategoria(Icons.Outlined.Restaurant, ColoresCategoria.Comida)
    "Transporte" -> VisualCategoria(Icons.Outlined.DirectionsBus, ColoresCategoria.Transporte)
    "Servicios" -> VisualCategoria(Icons.Outlined.Bolt, ColoresCategoria.Servicios)
    "Deudas" -> VisualCategoria(Icons.Outlined.CreditCard, ColoresCategoria.Deudas)
    "Educación" -> VisualCategoria(Icons.Outlined.School, ColoresCategoria.Educacion)
    "Entretenimiento" -> VisualCategoria(Icons.Outlined.Movie, ColoresCategoria.Entretenimiento)
    "Salario" -> VisualCategoria(Icons.Outlined.Payments, ColoresCategoria.Salario)
    "Otros ingresos" -> VisualCategoria(Icons.Outlined.AccountBalanceWallet, ColoresCategoria.OtrosIngresos)
    else -> null
}

private const val ALFA_CIRCULO = 0.15f

/** Sangría del divisor: 20 de padding + 40 del círculo + 12 de separación. */
private val SangriaDivisor = 72.dp

@Composable
fun IconoCategoria(visual: VisualCategoria, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(40.dp)
            .background(visual.color.copy(alpha = ALFA_CIRCULO), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(visual.icono, contentDescription = null, tint = visual.color, modifier = Modifier.size(20.dp))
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
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconoCategoria(visual)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(titulo, style = EstilosTexto.cuerpo, color = t.textoPrincipal)
            detalle()
        }
        final()
    }
}

@Composable
fun TextoDetalle(texto: String, color: Color = LocalTokens.current.textoSecundario) {
    Text(if (LocalCifrasOcultas.current) ocultarCifras(texto) else texto, style = EstilosTexto.detalle, color = color)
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
                    .background(t.gasto.copy(alpha = ALFA_CIRCULO))
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = t.gasto)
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
fun BarraProgreso(fraccion: Float, color: Color, modifier: Modifier = Modifier, alto: Dp = 6.dp) {
    val visible = fraccion.coerceIn(0f, 1f)
    Box(
        modifier
            .fillMaxWidth()
            .height(alto)
            .clip(CircleShape)
            .background(LocalTokens.current.divisor)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(visible, 0f..1f) }
    ) {
        Box(
            Modifier
                .fillMaxWidth(visible)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(color)
        )
    }
}

/** Sin tarjeta: solo ícono de línea y una frase corta. */
@Composable
fun EstadoVacio(icono: ImageVector, texto: String, modifier: Modifier = Modifier) {
    val t = LocalTokens.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icono, contentDescription = null, tint = t.textoSecundario, modifier = Modifier.size(32.dp))
        Text(
            texto,
            style = EstilosTexto.detalle,
            color = t.textoSecundario,
            textAlign = TextAlign.Center
        )
    }
}

// ---------- Previews ----------

@PreviewLightDark
@Composable
private fun PreviewFilas() = VistaPrevia {
    val t = LocalTokens.current
    SuperficiePlana(Modifier.fillMaxWidth(), relleno = androidx.compose.foundation.layout.PaddingValues()) {
        FilaLista(visualDeCategoria("Comida"), "Supermercado", detalle = { TextoDetalle("Comida · lun 9") }) {
            TextoMonto("-$45.20", color = t.gasto)
        }
        DivisorFila()
        FilaLista(visualDeCategoria("Salario"), "Quincena", detalle = { TextoDetalle("Salario · lun 9") }) {
            TextoMonto("+$270.00", color = t.ingreso)
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewEstadoVacio() = VistaPrevia {
    EstadoVacio(Icons.Outlined.ReceiptLong, "Aún no hay actividad")
}
