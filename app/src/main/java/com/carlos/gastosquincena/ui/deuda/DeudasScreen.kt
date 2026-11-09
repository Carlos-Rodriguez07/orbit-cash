package com.carlos.gastosquincena.ui.deuda

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.carlos.gastosquincena.data.entity.Deuda
import com.carlos.gastosquincena.domain.Dinero

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeudasScreen(
    onVolver: () -> Unit,
    onNueva: () -> Unit,
    onEditar: (Long) -> Unit,
    vm: DeudasViewModel = viewModel(factory = DeudasViewModel.Factory)
) {
    val estado by vm.uiState.collectAsStateWithLifecycle()
    var aArchivar by remember { mutableStateOf<Deuda?>(null) }
    var aReactivarConSaldo by remember { mutableStateOf<Deuda?>(null) }
    var inactivasVisibles by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Deudas") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onNueva) {
                Icon(Icons.Default.Add, contentDescription = "Agregar deuda")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (estado.deudas.isEmpty() && !estado.cargando) {
                item {
                    Text(
                        "No tienes deudas activas. Toca + para agregar una.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(estado.deudas, key = { it.id }) { deuda ->
                    FilaDeuda(
                        deuda,
                        onClick = { onEditar(deuda.id) },
                        onArchivar = { aArchivar = deuda }
                    )
                }
            }

            if (estado.inactivas.isNotEmpty()) {
                item {
                    EncabezadoInactivas(
                        cantidad = estado.inactivas.size,
                        visibles = inactivasVisibles,
                        onAlternar = { inactivasVisibles = !inactivasVisibles }
                    )
                }
                if (inactivasVisibles) {
                    items(estado.inactivas, key = { it.id }) { deuda ->
                        FilaDeudaInactiva(
                            deuda,
                            onReactivar = {
                                // Una deuda saldada necesita un saldo nuevo para volver a estar activa.
                                if (deuda.saldoCentavos > 0) vm.reactivar(deuda)
                                else aReactivarConSaldo = deuda
                            }
                        )
                    }
                }
            }
        }
    }

    aArchivar?.let { deuda ->
        AlertDialog(
            onDismissRequest = { aArchivar = null },
            title = { Text("¿Archivar deuda?") },
            text = {
                Text(
                    "\"${deuda.nombre}\" dejará de aparecer en los pagos de la quincena. " +
                        "Sus pagos se conservan y podrás reactivarla desde «Saldadas / archivadas»."
                )
            },
            confirmButton = {
                TextButton(onClick = { vm.archivar(deuda); aArchivar = null }) { Text("Archivar") }
            },
            dismissButton = { TextButton(onClick = { aArchivar = null }) { Text("Cancelar") } }
        )
    }

    aReactivarConSaldo?.let { deuda ->
        DialogoNuevoSaldo(
            deuda = deuda,
            onCancelar = { aReactivarConSaldo = null },
            onConfirmar = { saldo ->
                vm.reactivarConSaldo(deuda, saldo)
                aReactivarConSaldo = null
            }
        )
    }
}

@Composable
private fun FilaDeuda(deuda: Deuda, onClick: () -> Unit, onArchivar: () -> Unit) {
    val detalle = buildString {
        append("Pago mínimo ")
        append(Dinero.formatear(deuda.pagoMinimoCentavos))
        append(" · día ")
        append(deuda.diaPago)
        deuda.diaCorte?.let { append(" · corte día ").append(it) }
    }
    Card(onClick = onClick) {
        ListItem(
            headlineContent = { Text(deuda.nombre) },
            supportingContent = { Text(detalle) },
            trailingContent = {
                Column(horizontalAlignment = Alignment.End) {
                    Text(Dinero.formatear(deuda.saldoCentavos), fontWeight = FontWeight.SemiBold)
                    TextButton(onClick = onArchivar) { Text("Archivar") }
                }
            }
        )
    }
}

@Composable
private fun EncabezadoInactivas(cantidad: Int, visibles: Boolean, onAlternar: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onAlternar)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "Saldadas / archivadas ($cantidad)",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(1f)
        )
        Icon(
            if (visibles) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
            contentDescription = if (visibles) "Ocultar" else "Mostrar"
        )
    }
}

@Composable
private fun FilaDeudaInactiva(deuda: Deuda, onReactivar: () -> Unit) {
    Card {
        ListItem(
            headlineContent = { Text(deuda.nombre) },
            supportingContent = { Text(if (deuda.saldoCentavos > 0) "Archivada" else "Saldada") },
            trailingContent = {
                Column(horizontalAlignment = Alignment.End) {
                    Text(Dinero.formatear(deuda.saldoCentavos), fontWeight = FontWeight.SemiBold)
                    TextButton(onClick = onReactivar) { Text("Reactivar") }
                }
            }
        )
    }
}

@Composable
private fun DialogoNuevoSaldo(
    deuda: Deuda,
    onCancelar: () -> Unit,
    onConfirmar: (Long) -> Unit
) {
    var saldo by rememberSaveable { mutableStateOf("") }
    val centavos = Dinero.aCentavos(saldo)
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("Reactivar deuda") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("\"${deuda.nombre}\" está saldada. Escribe su nuevo saldo para reactivarla.")
                OutlinedTextField(
                    value = saldo,
                    onValueChange = { saldo = it },
                    label = { Text("Nuevo saldo") },
                    prefix = { Text("$") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { centavos?.let(onConfirmar) },
                enabled = centavos != null
            ) { Text("Reactivar") }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } }
    )
}
