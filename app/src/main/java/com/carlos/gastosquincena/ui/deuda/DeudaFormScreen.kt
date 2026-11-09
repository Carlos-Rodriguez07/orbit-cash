package com.carlos.gastosquincena.ui.deuda

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeudaFormScreen(
    onVolver: () -> Unit,
    vm: DeudaFormViewModel = viewModel(factory = DeudaFormViewModel.Factory)
) {
    val form by vm.form.collectAsStateWithLifecycle()

    LaunchedEffect(form.guardado) {
        if (form.guardado) onVolver()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (vm.esEdicion) "Editar deuda" else "Nueva deuda") },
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
                placeholder = { Text("Ej. Tarjeta BAC") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            CampoNumerico(form.saldo, vm::cambiarSaldo, "Saldo actual", prefijo = "$")
            CampoNumerico(form.tasaAnual, vm::cambiarTasaAnual, "Tasa de interés anual", sufijo = "%")
            CampoNumerico(form.pagoMinimo, vm::cambiarPagoMinimo, "Pago mínimo", prefijo = "$")
            CampoNumerico(form.diaPago, vm::cambiarDiaPago, "Día de pago (1–31)", soloEnteros = true)
            CampoNumerico(
                form.diaCorte,
                vm::cambiarDiaCorte,
                "Día de corte (opcional, tarjetas)",
                soloEnteros = true
            )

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

@Composable
private fun CampoNumerico(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    prefijo: String? = null,
    sufijo: String? = null,
    soloEnteros: Boolean = false
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        prefix = prefijo?.let { { Text(it) } },
        suffix = sufijo?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (soloEnteros) KeyboardType.Number else KeyboardType.Decimal
        ),
        modifier = Modifier.fillMaxWidth()
    )
}
