package kinox.orbitcash.ui.inicio

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kinox.orbitcash.domain.Dinero
import kinox.orbitcash.domain.PagoPendiente
import kinox.orbitcash.ui.components.LocalCifrasOcultas
import kinox.orbitcash.ui.components.MargenPantalla
import kinox.orbitcash.ui.components.TextoDetalle
import kinox.orbitcash.ui.components.ocultarCifras
import kinox.orbitcash.ui.theme.EstilosTexto
import kinox.orbitcash.ui.theme.LocalTokens
import kotlin.math.abs

/** Cuánto baja la luz por debajo de la cabecera antes de apagarse del todo. */
private val ColaDeLuz = 40.dp

/** El monto principal y los próximos pagos, sobre una luz que nace arriba y se apaga hacia abajo. */
@Composable
internal fun CabeceraInicio(
    estado: InicioUiState,
    /** Alto de la barra superior: la luz empieza detrás de ella. */
    altoSuperior: Dp,
    onAlternarCifras: () -> Unit,
    onPagar: (PagoPendiente) -> Unit,
    onQuitarPago: (PagoPendiente) -> Unit,
    onNuevoPagoFijo: () -> Unit
) {
    val t = LocalTokens.current
    val falta = estado.teQuedanCentavos < 0
    // El monto va siempre en el color de texto, que se lee mejor: si no alcanza, avisa la luz.
    val luz by animateColorAsState(if (falta) t.luzFalta else t.luz, label = "luz")
    Column(
        Modifier
            .fillMaxWidth()
            .luzSuperior(luz, t.luzReflejo, altoSuperior),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        MontoPrincipal(estado, falta, onAlternarCifras)
        SeccionPagos(estado, onPagar, onQuitarPago, onNuevoPagoFijo)
    }
}

/** Se sale de los márgenes de la lista para cubrir todo el ancho y la barra superior. */
private fun Modifier.luzSuperior(luz: Color, reflejo: Color, altoSuperior: Dp) = drawBehind {
    val margen = MargenPantalla.toPx()
    val origen = Offset(-margen, -altoSuperior.toPx())
    val tamano = Size(size.width + margen * 2, size.height + altoSuperior.toPx() + ColaDeLuz.toPx())
    drawRect(
        Brush.radialGradient(
            0f to luz,
            0.45f to luz.copy(alpha = 0.85f),
            0.75f to luz.copy(alpha = 0.38f),
            1f to luz.copy(alpha = 0f),
            center = origen + Offset(tamano.width * 0.2f, 0f),
            radius = tamano.height
        ),
        origen,
        tamano
    )
    drawRect(
        Brush.radialGradient(
            listOf(reflejo, reflejo.copy(alpha = 0f)),
            center = origen + Offset(tamano.width, 0f),
            radius = tamano.width * 0.7f
        ),
        origen,
        tamano
    )
}

@Composable
private fun MontoPrincipal(estado: InicioUiState, falta: Boolean, onAlternarCifras: () -> Unit) {
    val t = LocalTokens.current
    val ocultas = LocalCifrasOcultas.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                onClickLabel = if (ocultas) "Mostrar las cifras" else "Ocultar las cifras",
                role = Role.Button,
                onClick = onAlternarCifras
            )
            .padding(top = 8.dp)
    ) {
        TextoDetalle(if (falta) "Te faltan" else "Te quedan", color = t.sobreLuz)
        val monto = Dinero.formatear(abs(estado.teQuedanCentavos))
        BasicText(
            text = if (ocultas) buildAnnotatedString { append(ocultarCifras(monto)) } else conCentavosSuaves(monto, t.sobreLuz),
            style = EstilosTexto.montoHero.copy(color = t.textoPrincipal, letterSpacing = (-1.5).sp),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = 50.sp)
        )
        TextoDetalle(
            when {
                ocultas -> "Toca para mostrar las cifras"
                estado.pendienteCentavos > 0 -> "después de pagar lo pendiente"
                else -> "después de tus gastos"
            },
            color = t.sobreLuz
        )
    }
}

/** "$423.00" con ".00" más claro, para que la cifra se lea de un vistazo. */
private fun conCentavosSuaves(monto: String, suave: Color) = buildAnnotatedString {
    append(monto.substringBeforeLast('.'))
    withStyle(SpanStyle(color = suave.copy(alpha = 0.75f))) { append(monto.drop(monto.substringBeforeLast('.').length)) }
}

@Composable
private fun SeccionPagos(
    estado: InicioUiState,
    onPagar: (PagoPendiente) -> Unit,
    onQuitarPago: (PagoPendiente) -> Unit,
    onNuevoPagoFijo: () -> Unit
) {
    val t = LocalTokens.current
    if (estado.cargando && estado.pagos.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Próximos pagos",
                style = EstilosTexto.tituloSeccion,
                color = t.textoPrincipal,
                modifier = Modifier.weight(1f)
            )
            // Las tarjetas que no caben quedan fuera de la vista: el número avisa que hay más.
            val porPagar = estado.pagos.count { !it.pagado }
            if (porPagar > 0) TextoDetalle("$porPagar por pagar", color = t.sobreLuz)
        }
        if (estado.pagos.isEmpty()) {
            TextoDetalle("Nada por pagar en ${estado.periodo.tipo.este}.", color = t.sobreLuz)
            EnlaceAccion("Agregar un pago fijo", onNuevoPagoFijo, color = t.textoPrincipal)
        } else {
            TarjetasDePago(estado.pagos, onPagar, onQuitarPago)
        }
    }
}
