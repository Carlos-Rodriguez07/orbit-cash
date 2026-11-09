package com.carlos.gastosquincena.ui.deuda

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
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
                    FilaDeuda(deuda, onClick = { onEditar(deuda.id) })
                }
            }
        }
    }
}

@Composable
private fun FilaDeuda(deuda: Deuda, onClick: () -> Unit) {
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
                Text(Dinero.formatear(deuda.saldoCentavos), fontWeight = FontWeight.SemiBold)
            }
        )
    }
}
