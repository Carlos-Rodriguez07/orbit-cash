package kinox.orbitcash.ui.inicio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kinox.orbitcash.domain.Dinero
import kinox.orbitcash.ui.components.LocalCifrasOcultas
import kinox.orbitcash.ui.components.LocalLuzFalta
import kinox.orbitcash.ui.components.MontoGrande
import kinox.orbitcash.ui.components.hastaElBorde
import kinox.orbitcash.ui.theme.EstilosTexto
import kinox.orbitcash.ui.theme.LocalTokens
import kotlin.math.abs

/** Lo que se puede crear o abrir desde Inicio. */
class AccionesInicio(
    val registrar: () -> Unit = {},
    val registrarIngreso: () -> Unit = {},
    val nuevoPagoFijo: () -> Unit = {},
    val nuevaDeuda: () -> Unit = {},
    val nuevaMeta: () -> Unit = {}
)

/** El dinero de uso diario. Tocarlo oculta o muestra las cifras. */
@Composable
internal fun MontoPrincipal(estado: InicioUiState, onAlternarCifras: () -> Unit) {
    val ocultas = LocalCifrasOcultas.current
    val enNegativo = estado.dineroCentavos < 0
    val falta = enNegativo || estado.noAlcanzaCentavos > 0
    // El monto va siempre en el color de texto, que se lee mejor: si no alcanza, avisa la luz.
    val luzFalta = LocalLuzFalta.current
    DisposableEffect(falta) {
        luzFalta.value = falta
        onDispose { luzFalta.value = false }
    }
    Column(
        Modifier
            .hastaElBorde(8.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                onClickLabel = if (ocultas) "Mostrar las cifras" else "Ocultar las cifras",
                role = Role.Button,
                onClick = onAlternarCifras
            )
            .padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MontoGrande(
            etiqueta = if (enNegativo) "Te faltan" else "Tienes",
            centavos = abs(estado.dineroCentavos),
            detalle = when {
                ocultas -> "Toca para mostrar las cifras"
                enNegativo -> "Has gastado más de lo que anotaste como ingreso"
                estado.pendienteCentavos > 0 -> "Te falta pagar ${Dinero.formatear(estado.pendienteCentavos)}"
                else -> "Tu dinero de uso diario"
            }
        )
        if (!ocultas && !enNegativo && estado.noAlcanzaCentavos > 0) {
            Pildora("No alcanza para todo: faltan ${Dinero.formatearCorto(estado.noAlcanzaCentavos)}")
        }
    }
}

@Composable
private fun Pildora(texto: String) {
    val t = LocalTokens.current
    Text(
        texto,
        style = EstilosTexto.detalle.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
        color = t.textoPrincipal,
        modifier = Modifier
            .background(t.pastilla, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp)
    )
}

/** Accesos para crear; registrar un gasto es el más usado y va destacado. */
@Composable
internal fun FilaAcciones(acciones: AccionesInicio) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        AccionCircular("Registrar", Icons.Outlined.Add, acciones.registrar, Modifier.weight(1f), destacada = true)
        AccionCircular("Pago fijo", Icons.Outlined.EventRepeat, acciones.nuevoPagoFijo, Modifier.weight(1f))
        AccionCircular("Cuotas", Icons.Outlined.CreditCard, acciones.nuevaDeuda, Modifier.weight(1f))
        AccionCircular("Meta", Icons.Outlined.Savings, acciones.nuevaMeta, Modifier.weight(1f))
    }
}

@Composable
private fun AccionCircular(
    nombre: String,
    icono: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier,
    destacada: Boolean = false
) {
    val t = LocalTokens.current
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            Modifier
                .size(52.dp)
                .background(if (destacada) t.acentoRelleno else t.pastilla, CircleShape)
                .then(if (destacada) Modifier else Modifier.border(1.dp, t.bordeFuerte, CircleShape)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icono, contentDescription = null, modifier = Modifier.size(24.dp),
                tint = if (destacada) t.sobreAcento else t.icono
            )
        }
        BasicText(
            nombre,
            style = EstilosTexto.detalle.copy(color = t.textoPrincipal, fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 13.sp)
        )
    }
}
