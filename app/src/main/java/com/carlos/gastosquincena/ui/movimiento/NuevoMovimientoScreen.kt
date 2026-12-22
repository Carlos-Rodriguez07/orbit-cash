package com.carlos.gastosquincena.ui.movimiento

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.carlos.gastosquincena.data.entity.TipoMovimiento
import com.carlos.gastosquincena.ui.components.BotonSecundario
import com.carlos.gastosquincena.ui.components.CampoMonto
import com.carlos.gastosquincena.ui.components.CampoTexto
import com.carlos.gastosquincena.ui.components.ChipSeleccion
import com.carlos.gastosquincena.ui.components.FormularioApp
import com.carlos.gastosquincena.ui.components.MensajeError
import com.carlos.gastosquincena.ui.components.SelectorCategoria
import com.carlos.gastosquincena.ui.components.TecladoNumerico
import com.carlos.gastosquincena.ui.theme.EstilosTexto
import com.carlos.gastosquincena.ui.theme.LocalTokens
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val formatoFecha = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM yyyy", Locale("es"))

/** El monto que se va escribiendo con el teclado numérico. */
@Composable
private fun MontoEscrito(monto: String) {
    val t = LocalTokens.current
    Text(
        if (monto.isEmpty()) "$0" else "$$monto",
        style = EstilosTexto.montoHero,
        color = if (monto.isEmpty()) t.textoSecundario else t.textoPrincipal,
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Monto: ${monto.ifEmpty { "0" }}" }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NuevoMovimientoScreen(
    onVolver: () -> Unit,
    vm: NuevoMovimientoViewModel = viewModel(factory = NuevoMovimientoViewModel.Factory)
) {
    val form by vm.form.collectAsStateWithLifecycle()
    val categorias by vm.categorias.collectAsStateWithLifecycle()
    // Registrar usa el teclado grande; al editar se corrige el monto con el del sistema.
    val conTecladoPropio = !vm.esEdicion
    var mostrarCalendario by remember { mutableStateOf(false) }

    LaunchedEffect(form.guardado) {
        if (form.guardado) onVolver()
    }

    FormularioApp(
        titulo = (if (vm.esEdicion) "Editar " else "Nuevo ") +
            if (form.tipo == TipoMovimiento.INGRESO) "ingreso" else "gasto",
        onVolver = onVolver,
        onGuardar = vm::guardar,
        guardarHabilitado = !form.cargando && !form.guardando,
        sobreGuardar = {
            // Al escribir la descripción sale el teclado del sistema y este le deja el espacio.
            if (conTecladoPropio && !WindowInsets.isImeVisible) {
                TecladoNumerico(
                    onTecla = vm::presionarTecla,
                    onBorrar = vm::borrarTecla,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
                )
            }
        }
    ) {
        if (conTecladoPropio) {
            MontoEscrito(form.monto)
        } else {
            CampoMonto(valor = form.monto, onCambio = vm::cambiarMonto, etiqueta = "Monto")
        }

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

        // El error va arriba, junto a lo que hay que corregir y donde el teclado no lo deja fuera de vista.
        form.error?.let { MensajeError(it) }

        SelectorCategoria(
            categorias, form.categoriaId, vm::cambiarCategoria, vm::crearCategoria, enFilas = conTecladoPropio
        )

        CampoTexto(
            valor = form.descripcion,
            onCambio = vm::cambiarDescripcion,
            etiqueta = "Descripción (opcional)",
            placeholder = "Ej. Almuerzo, pasaje, salario…"
        )

        BotonSecundario(
            form.fecha.format(formatoFecha).replaceFirstChar { it.uppercase() },
            { mostrarCalendario = true },
            modifier = Modifier.fillMaxWidth(),
            icono = Icons.Outlined.DateRange
        )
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
