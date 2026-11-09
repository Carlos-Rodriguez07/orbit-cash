package com.carlos.gastosquincena.ui.obligacion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.carlos.gastosquincena.data.entity.Frecuencia

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ObligacionFormScreen(
    onVolver: () -> Unit,
    vm: ObligacionFormViewModel = viewModel(factory = ObligacionFormViewModel.Factory)
) {
    val form by vm.form.collectAsStateWithLifecycle()
    val categorias by vm.categorias.collectAsStateWithLifecycle()

    LaunchedEffect(form.guardado) {
        if (form.guardado) onVolver()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (vm.esEdicion) "Editar obligación" else "Nueva obligación") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = form.nombre,
                onValueChange = vm::cambiarNombre,
                label = { Text("Nombre") },
                placeholder = { Text("Ej. Internet, cuota universidad…") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = form.monto,
                onValueChange = vm::cambiarMonto,
                label = { Text("Monto") },
                prefix = { Text("$") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            Text("Frecuencia", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = form.frecuencia == Frecuencia.MENSUAL,
                    onClick = { vm.cambiarFrecuencia(Frecuencia.MENSUAL) },
                    label = { Text("Mensual") }
                )
                FilterChip(
                    selected = form.frecuencia == Frecuencia.QUINCENAL,
                    onClick = { vm.cambiarFrecuencia(Frecuencia.QUINCENAL) },
                    label = { Text("Quincenal") }
                )
            }

            OutlinedTextField(
                value = form.diaVencimiento,
                onValueChange = vm::cambiarDia,
                label = {
                    Text(
                        if (form.frecuencia == Frecuencia.QUINCENAL) "Día en la 1.ª quincena (1–15)"
                        else "Día de vencimiento (1–31)"
                    )
                },
                supportingText = if (form.frecuencia == Frecuencia.QUINCENAL) {
                    { Text("En la 2.ª quincena vence ese día + 15") }
                } else {
                    null
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            Text("Categoría", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categorias, key = { it.id }) { c ->
                    FilterChip(
                        selected = form.categoriaId == c.id,
                        onClick = { vm.cambiarCategoria(c.id) },
                        label = { Text(c.nombre) }
                    )
                }
            }

            form.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = vm::guardar,
                enabled = !form.cargando && !form.guardando,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Guardar")
            }
        }
    }
}
