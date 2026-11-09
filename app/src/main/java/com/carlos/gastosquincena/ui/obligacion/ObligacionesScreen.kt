package com.carlos.gastosquincena.ui.obligacion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.carlos.gastosquincena.data.entity.Frecuencia
import com.carlos.gastosquincena.data.entity.Obligacion
import com.carlos.gastosquincena.domain.Dinero

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ObligacionesScreen(
    onVolver: () -> Unit,
    onNueva: () -> Unit,
    onEditar: (Long) -> Unit,
    vm: ObligacionesViewModel = viewModel(factory = ObligacionesViewModel.Factory)
) {
    val estado by vm.uiState.collectAsStateWithLifecycle()
    var aArchivar by remember { mutableStateOf<Obligacion?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Obligaciones fijas") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onNueva) {
                Icon(Icons.Default.Add, contentDescription = "Agregar obligación")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (estado.obligaciones.isEmpty() && !estado.cargando) {
                item {
                    Text(
                        "No tienes obligaciones fijas. Toca + para agregar una.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(estado.obligaciones, key = { it.id }) { obligacion ->
                    FilaObligacion(
                        obligacion,
                        onClick = { onEditar(obligacion.id) },
                        onArchivar = { aArchivar = obligacion }
                    )
                }
            }
        }
    }

    aArchivar?.let { obligacion ->
        AlertDialog(
            onDismissRequest = { aArchivar = null },
            title = { Text("¿Archivar obligación?") },
            text = {
                Text(
                    "\"${obligacion.nombre}\" dejará de aparecer en los pagos de la quincena. " +
                        "Los pagos ya registrados se conservan."
                )
            },
            confirmButton = {
                TextButton(onClick = { vm.archivar(obligacion); aArchivar = null }) { Text("Archivar") }
            },
            dismissButton = { TextButton(onClick = { aArchivar = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun FilaObligacion(obligacion: Obligacion, onClick: () -> Unit, onArchivar: () -> Unit) {
    val detalle = when (obligacion.frecuencia) {
        Frecuencia.MENSUAL -> "Mensual · día ${obligacion.diaVencimiento}"
        Frecuencia.QUINCENAL ->
            "Quincenal · días ${obligacion.diaVencimiento} y ${obligacion.diaVencimiento + 15}"
    }
    Card(onClick = onClick) {
        ListItem(
            headlineContent = { Text(obligacion.nombre) },
            supportingContent = { Text(detalle) },
            trailingContent = {
                Column(horizontalAlignment = Alignment.End) {
                    Text(Dinero.formatear(obligacion.montoCentavos), fontWeight = FontWeight.SemiBold)
                    TextButton(onClick = onArchivar) { Text("Archivar") }
                }
            }
        )
    }
}
