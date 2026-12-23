package kinox.orbitcash.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kinox.orbitcash.ui.theme.EstilosTexto
import kinox.orbitcash.ui.theme.LocalTokens
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val formatoMes = DateTimeFormatter.ofPattern("MMMM yyyy", Locale("es"))
private val formatoDia = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale("es"))
private val DiasDeLaSemana = listOf("L", "M", "M", "J", "V", "S", "D")

/** "Martes 22 de diciembre" */
fun LocalDate.enTexto(): String = format(formatoDia).replaceFirstChar { it.uppercase() }

/** Los días del mes en semanas que empiezan en lunes; null en los huecos del principio. */
internal fun YearMonth.semanas(): List<List<LocalDate?>> {
    val huecos = List<LocalDate?>(atDay(1).dayOfWeek.value - 1) { null }
    return (huecos + (1..lengthOfMonth()).map(::atDay)).chunked(7)
}

/** Calendario de un mes para elegir un día. */
@Composable
fun DialogoFecha(inicial: LocalDate, onElegir: (LocalDate) -> Unit, onCancelar: () -> Unit) {
    val t = LocalTokens.current
    var elegido by rememberSaveable { mutableStateOf(inicial) }
    var mes by rememberSaveable { mutableStateOf(YearMonth.from(inicial)) }
    DialogoApp(elegido.enTexto(), "Aceptar", { onElegir(elegido) }, onCancelar) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { mes = mes.minusMonths(1) }) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, "Mes anterior", tint = t.textoPrincipal)
                }
                Text(
                    mes.format(formatoMes).replaceFirstChar { it.uppercase() },
                    style = EstilosTexto.boton,
                    color = t.textoPrincipal,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { mes = mes.plusMonths(1) }) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, "Mes siguiente", tint = t.textoPrincipal)
                }
            }
            Row(Modifier.fillMaxWidth().clearAndSetSemantics { }) {
                DiasDeLaSemana.forEach {
                    Text(
                        it, style = EstilosTexto.detalle, color = t.textoSecundario,
                        textAlign = TextAlign.Center, modifier = Modifier.weight(1f)
                    )
                }
            }
            mes.semanas().forEach { semana ->
                Row(Modifier.fillMaxWidth()) {
                    semana.forEach { dia ->
                        if (dia == null) Spacer(Modifier.weight(1f)) else Dia(dia, dia == elegido, Modifier.weight(1f)) { elegido = dia }
                    }
                    repeat(7 - semana.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun Dia(dia: LocalDate, elegido: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val t = LocalTokens.current
    val esHoy = dia == LocalDate.now()
    Box(
        modifier
            .height(44.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(if (elegido) t.acentoRelleno else Color.Transparent)
            .selectable(selected = elegido, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = dia.enTexto() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            "${dia.dayOfMonth}",
            style = EstilosTexto.boton,
            color = when {
                elegido -> t.sobreAcento
                esHoy -> t.acento
                else -> t.textoPrincipal
            },
            modifier = Modifier.clearAndSetSemantics { }
        )
    }
}
