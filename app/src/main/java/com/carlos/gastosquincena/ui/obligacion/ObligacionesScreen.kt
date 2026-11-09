package com.carlos.gastosquincena.ui.obligacion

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
                    FilaObligacion(obligacion, onClick = { onEditar(obligacion.id) })
                }
            }
        }
    }
}

@Composable
private fun FilaObligacion(obligacion: Obligacion, onClick: () -> Unit) {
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
                Text(Dinero.formatear(obligacion.montoCentavos), fontWeight = FontWeight.SemiBold)
            }
        )
    }
}
