package com.carlos.gastosquincena.ui.movimiento

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.carlos.gastosquincena.data.entity.TipoMovimiento
import com.carlos.gastosquincena.ui.components.BotonSecundario
import com.carlos.gastosquincena.ui.components.CampoMonto
import com.carlos.gastosquincena.ui.components.CampoTexto
import com.carlos.gastosquincena.ui.components.ChipSeleccion
import com.carlos.gastosquincena.ui.components.EtiquetaCampo
import com.carlos.gastosquincena.ui.components.FormularioApp
import com.carlos.gastosquincena.ui.components.MensajeError
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val formatoFecha = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM yyyy", Locale("es"))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NuevoMovimientoScreen(
    onVolver: () -> Unit,
    vm: NuevoMovimientoViewModel = viewModel(factory = NuevoMovimientoViewModel.Factory)
) {
    val form by vm.form.collectAsStateWithLifecycle()
    val categorias by vm.categorias.collectAsStateWithLifecycle()
    var mostrarCalendario by remember { mutableStateOf(false) }

    LaunchedEffect(form.guardado) {
        if (form.guardado) onVolver()
    }

    FormularioApp(
        titulo = if (vm.esEdicion) "Editar movimiento" else "Nuevo movimiento",
        onVolver = onVolver,
        onGuardar = vm::guardar,
        guardarHabilitado = !form.cargando && !form.guardando
    ) {
        CampoMonto(valor = form.monto, onCambio = vm::cambiarMonto, etiqueta = "Monto")

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChipSeleccion(
                seleccionado = form.tipo == TipoMovimiento.GASTO,
                onClick = { vm.cambiarTipo(TipoMovimiento.GASTO) },
                texto = "Gasto"
            )
            ChipSeleccion(
                seleccionado = form.tipo == TipoMovimiento.INGRESO,
                onClick = { vm.cambiarTipo(TipoMovimiento.INGRESO) },
                texto = "Ingreso"
            )
        }

        CampoTexto(
            valor = form.descripcion,
            onCambio = vm::cambiarDescripcion,
            etiqueta = "Descripción",
            placeholder = "Ej. Almuerzo, pasaje, salario…"
        )

        Column {
            EtiquetaCampo("Categoría")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categorias, key = { it.id }) { c ->
                    ChipSeleccion(
                        seleccionado = form.categoriaId == c.id,
                        onClick = { vm.cambiarCategoria(c.id) },
                        texto = c.nombre
                    )
                }
            }
        }

        BotonSecundario(
            form.fecha.format(formatoFecha).replaceFirstChar { it.uppercase() },
            { mostrarCalendario = true },
            modifier = Modifier.fillMaxWidth(),
            icono = Icons.Outlined.DateRange
        )

        form.error?.let { MensajeError(it) }
    }

    if (mostrarCalendario) {
        // El DatePicker trabaja en milisegundos UTC; convertimos con ZoneOffset.UTC para no correr el día.
        val estadoFecha = rememberDatePickerState(
            initialSelectedDateMillis = form.fecha.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { mostrarCalendario = false },
            confirmButton = {
                TextButton(onClick = {
                    estadoFecha.selectedDateMillis?.let { ms ->
                        vm.cambiarFecha(Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    mostrarCalendario = false
                }) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarCalendario = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = estadoFecha)
        }
    }
}
