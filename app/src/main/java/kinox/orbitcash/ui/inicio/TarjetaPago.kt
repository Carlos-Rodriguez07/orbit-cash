package kinox.orbitcash.ui.inicio

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kinox.orbitcash.domain.Dinero
import kinox.orbitcash.domain.PagoPendiente
import kinox.orbitcash.domain.Urgencia
import kinox.orbitcash.domain.porUrgencia
import kinox.orbitcash.domain.urgencia
import kinox.orbitcash.ui.components.LocalCifrasOcultas
import kinox.orbitcash.ui.components.MargenPantalla
import kinox.orbitcash.ui.components.TextoDetalle
import kinox.orbitcash.ui.components.ocultarCifras
import kinox.orbitcash.ui.components.visualDeCategoria
import kinox.orbitcash.ui.theme.ColoresTarjeta
import kinox.orbitcash.ui.theme.EstilosTexto
import kinox.orbitcash.ui.theme.LocalTokens
import kinox.orbitcash.ui.theme.TarjetasPago
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val formatoDia = DateTimeFormatter.ofPattern("EEE d", Locale("es"))
private val formatoDisponible = DateTimeFormatter.ofPattern("d MMM", Locale("es"))
private val FormaTarjetaPago = RoundedCornerShape(20.dp)
private val FormaBoton = RoundedCornerShape(percent = 50)
private val AnchoTarjeta = 152.dp

/** Se deslizan de lado y llegan hasta los bordes de la pantalla; la más urgente va primero. */
@Composable
internal fun TarjetasDePago(
    pagos: List<PagoPendiente>,
    onPagar: (PagoPendiente) -> Unit,
    onQuitarPago: (PagoPendiente) -> Unit
) {
    Row(
        Modifier
            .hastaElBorde(MargenPantalla)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = MargenPantalla)
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        pagos.porUrgencia().forEach { pago ->
            key(pago.origen, pago.refId, pago.vez) {
                TarjetaPago(pago, onPagar = { onPagar(pago) }, onQuitarPago = { onQuitarPago(pago) })
            }
        }
    }
}

private fun Modifier.hastaElBorde(margen: Dp) = layout { medible, limites ->
    val ancho = limites.maxWidth + margen.roundToPx() * 2
    val puesto = medible.measure(limites.copy(minWidth = ancho, maxWidth = ancho))
    layout(limites.maxWidth, puesto.height) { puesto.place(-margen.roundToPx(), 0) }
}

@Composable
private fun TarjetaPago(pago: PagoPendiente, onPagar: () -> Unit, onQuitarPago: () -> Unit) {
    val t = LocalTokens.current
    val hoy = LocalDate.now()
    val urgencia = pago.urgencia(hoy)
    val colores = when (urgencia) {
        Urgencia.VENCIDO -> TarjetasPago.Vencido
        Urgencia.PRONTO -> TarjetasPago.Pronto
        Urgencia.CON_TIEMPO -> TarjetasPago.ConTiempo
        Urgencia.PAGADO -> ColoresTarjeta(t.superficiePlana, t.superficiePlana, t.textoPrincipal)
    }
    val arriba by animateColorAsState(colores.arriba, label = "arriba")
    val abajo by animateColorAsState(colores.abajo, label = "abajo")
    val texto by animateColorAsState(colores.texto, label = "texto")
    val vibracion = LocalHapticFeedback.current
    // Mientras se guarda, la tarjeta sigue en pantalla: un segundo toque no debe pagar otra vez.
    var enviado by remember(pago.pagado) { mutableStateOf(false) }
    Column(
        Modifier
            .width(AnchoTarjeta)
            .fillMaxHeight()
            .clip(FormaTarjetaPago)
            .background(Brush.linearGradient(listOf(arriba, abajo)))
            .then(if (pago.pagado) Modifier.border(1.dp, t.bordePlano, FormaTarjetaPago) else Modifier)
            .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 14.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                visualDeCategoria(pago.categoriaNombre, pago.categoriaIcono).icono,
                contentDescription = null,
                tint = texto,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.weight(1f))
            when {
                pago.pagado -> BotonTarjeta("Quitar", "Quitar el pago de ${pago.nombre}", null, t.acento, onQuitarPago)
                pago.sePuedePagar(hoy) -> BotonTarjeta("Pagar", "Pagar ${pago.nombre}", colores.texto, Color.White) {
                    if (!enviado) {
                        enviado = true
                        vibracion.performHapticFeedback(HapticFeedbackType.Confirm)
                        onPagar()
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(pago.nombre, style = EstilosTexto.detalle, color = texto, maxLines = 1, overflow = TextOverflow.Ellipsis)
        BasicText(
            Dinero.formatear(pago.montoCentavos).let { if (LocalCifrasOcultas.current) ocultarCifras(it) else it },
            style = EstilosTexto.montoFila.copy(color = texto),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 21.sp)
        )
        TextoDetalle(
            when {
                pago.pagado -> "Pagado"
                !pago.sePuedePagar(hoy) ->
                    "Desde el ${pago.disponibleDesde.format(formatoDisponible).replace(".", "")}"
                urgencia == Urgencia.VENCIDO -> "Venció ${pago.vence.format(formatoDia)}"
                pago.vence == hoy -> "Vence hoy"
                else -> "Vence ${pago.vence.format(formatoDia)}"
            },
            color = if (pago.pagado) t.ingreso else texto
        )
    }
}

/** La pastilla es pequeña, pero se puede tocar en un área de 48dp de alto. */
@Composable
private fun BotonTarjeta(texto: String, etiquetaClic: String, fondo: Color?, color: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(FormaBoton)
            .clickable(onClickLabel = etiquetaClic, role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            texto,
            style = EstilosTexto.detalle.copy(fontWeight = EstilosTexto.boton.fontWeight),
            color = color,
            modifier = Modifier
                .then(if (fondo != null) Modifier.background(fondo, FormaBoton) else Modifier)
                .padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }
}
