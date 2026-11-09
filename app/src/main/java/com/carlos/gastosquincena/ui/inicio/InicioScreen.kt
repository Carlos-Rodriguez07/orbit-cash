package com.carlos.gastosquincena.ui.inicio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.carlos.gastosquincena.data.entity.MovimientoConCategoria
import com.carlos.gastosquincena.data.entity.TipoMovimiento
import com.carlos.gastosquincena.domain.Dinero
import com.carlos.gastosquincena.domain.OrigenPago
import com.carlos.gastosquincena.domain.PagoPendiente
import com.carlos.gastosquincena.domain.Quincena
import com.carlos.gastosquincena.ui.theme.ColoresMonto
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val formatoDia = DateTimeFormatter.ofPattern("EEE d", Locale("es"))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InicioScreen(
    onNuevoMovimiento: () -> Unit,
    onVerDeudas: () -> Unit,
    onVerObligaciones: () -> Unit,
    vm: InicioViewModel = viewModel(factory = InicioViewModel.Factory)
) {
    val estado by vm.uiState.collectAsStateWithLifecycle()
    var aEliminar by remember { mutableStateOf<MovimientoConCategoria?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Mis gastos") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onNuevoMovimiento) {
                Icon(Icons.Default.Add, contentDescription = "Agregar movimiento")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SelectorQuincena(
                    quincena = estado.quincena,
                    onAnterior = vm::quincenaAnterior,
                    onSiguiente = vm::quincenaSiguiente,
                    onHoy = vm::irAQuincenaActual
                )
            }
            item { TarjetaResumen(estado) }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onVerDeudas, modifier = Modifier.weight(1f)) {
                        Text("Deudas")
                    }
                    OutlinedButton(onClick = onVerObligaciones, modifier = Modifier.weight(1f)) {
                        Text("Obligaciones fijas")
                    }
                }
            }

            item { TituloSeccion("Pagos de esta quincena") }
            if (estado.pagos.isEmpty()) {
                item { TextoVacio("No hay obligaciones ni deudas que venzan en esta quincena.") }
            } else {
                items(estado.pagos, key = { "${it.origen}-${it.refId}" }) { pago ->
                    FilaPago(pago, onPagar = { vm.pagar(pago) })
                }
            }

            item { TituloSeccion("Movimientos") }
            if (estado.movimientos.isEmpty() && !estado.cargando) {
                item { TextoVacio("Aún no hay movimientos. Toca + para registrar uno.") }
            } else {
                items(estado.movimientos, key = { it.movimiento.id }) { item ->
                    FilaMovimiento(item, onEliminar = { aEliminar = item })
                }
            }
        }
    }

    aEliminar?.let { item ->
        AlertDialog(
            onDismissRequest = { aEliminar = null },
            title = { Text("¿Eliminar movimiento?") },
            text = { Text("\"${item.movimiento.descripcion}\" por ${Dinero.formatear(item.movimiento.montoCentavos)}") },
            confirmButton = {
                TextButton(onClick = { vm.eliminar(item); aEliminar = null }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { aEliminar = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun SelectorQuincena(
    quincena: Quincena,
    onAnterior: () -> Unit,
    onSiguiente: () -> Unit,
    onHoy: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onAnterior) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Quincena anterior")
        }
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(quincena.etiqueta(), style = MaterialTheme.typography.titleMedium)
            Text(quincena.rango(), style = MaterialTheme.typography.bodySmall)
            if (quincena != Quincena.actual()) {
                TextButton(onClick = onHoy) { Text("Ir a la actual") }
            }
        }
        IconButton(onClick = onSiguiente) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Quincena siguiente")
        }
    }
}

@Composable
private fun TarjetaResumen(estado: InicioUiState) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text("Disponible después de pagos", style = MaterialTheme.typography.labelLarge)
            Text(
                Dinero.formatear(estado.disponibleCentavos),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = if (estado.disponibleCentavos < 0) ColoresMonto.gasto else Color.Unspecified
            )
            Spacer(Modifier.height(12.dp))
            FilaDato("Ingresos", estado.resumen.ingresosCentavos)
            FilaDato("Gastos", estado.resumen.gastosCentavos)
            FilaDato("Pagos pendientes", estado.pendienteCentavos)
        }
    }
}

@Composable
private fun FilaDato(etiqueta: String, centavos: Long) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(etiqueta, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(Dinero.formatear(centavos), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun FilaPago(pago: PagoPendiente, onPagar: () -> Unit) {
    val hoy = LocalDate.now()
    val vencido = !pago.pagado && pago.vence.isBefore(hoy)
    val detalle = buildString {
        append(if (pago.origen == OrigenPago.DEUDA) "Deuda" else "Fijo")
        append(" · vence ")
        append(pago.vence.format(formatoDia))
        if (vencido) append(" · ¡vencido!")
    }
    Card {
        ListItem(
            headlineContent = { Text(pago.nombre) },
            supportingContent = {
                Text(detalle, color = if (vencido) ColoresMonto.gasto else Color.Unspecified)
            },
            trailingContent = {
                Column(horizontalAlignment = Alignment.End) {
                    Text(Dinero.formatear(pago.montoCentavos), fontWeight = FontWeight.SemiBold)
                    if (pago.pagado) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = ColoresMonto.ingreso)
                            Text("Pagado", style = MaterialTheme.typography.labelMedium)
                        }
                    } else {
                        FilledTonalButton(onClick = onPagar) { Text("Pagar") }
                    }
                }
            }
        )
    }
}

@Composable
private fun FilaMovimiento(item: MovimientoConCategoria, onEliminar: () -> Unit) {
    val m = item.movimiento
    val esIngreso = m.tipo == TipoMovimiento.INGRESO
    val fecha = LocalDate.ofEpochDay(m.fecha).format(formatoDia)
    Column {
        ListItem(
            headlineContent = { Text(m.descripcion) },
            supportingContent = { Text("${item.categoriaNombre ?: "Sin categoría"} · $fecha") },
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        (if (esIngreso) "+" else "-") + Dinero.formatear(m.montoCentavos),
                        color = if (esIngreso) ColoresMonto.ingreso else ColoresMonto.gasto,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(onClick = onEliminar) {
                        Icon(Icons.Default.Delete, contentDescription = "Eliminar")
                    }
                }
            }
        )
        HorizontalDivider()
    }
}

@Composable
private fun TituloSeccion(texto: String) {
    Text(
        texto,
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
private fun TextoVacio(texto: String) {
    Text(
        texto,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
