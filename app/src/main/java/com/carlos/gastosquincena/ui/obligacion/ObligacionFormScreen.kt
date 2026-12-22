package com.carlos.gastosquincena.ui.obligacion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.carlos.gastosquincena.data.entity.Frecuencia
import com.carlos.gastosquincena.ui.components.CampoTexto
import com.carlos.gastosquincena.ui.components.ChipSeleccion
import com.carlos.gastosquincena.ui.components.EtiquetaCampo
import com.carlos.gastosquincena.ui.components.FormularioApp
import com.carlos.gastosquincena.ui.components.MensajeError
import com.carlos.gastosquincena.ui.components.SelectorCategoria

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

    FormularioApp(
        titulo = if (vm.esEdicion) "Editar pago fijo" else "Nuevo pago fijo",
        onVolver = onVolver,
        onGuardar = vm::guardar,
        guardarHabilitado = !form.cargando && !form.guardando
    ) {
        CampoTexto(
            valor = form.nombre,
            onCambio = vm::cambiarNombre,
            etiqueta = "Nombre",
            placeholder = "Ej. Internet, cuota universidad…"
        )

        CampoTexto(
            valor = form.monto,
            onCambio = vm::cambiarMonto,
            etiqueta = "Monto",
            prefijo = "$",
            teclado = KeyboardType.Decimal
        )

        Column {
            EtiquetaCampo("Frecuencia")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChipSeleccion(
                    seleccionado = form.frecuencia == Frecuencia.MENSUAL,
                    onClick = { vm.cambiarFrecuencia(Frecuencia.MENSUAL) },
                    texto = "Mensual"
                )
                ChipSeleccion(
                    seleccionado = form.frecuencia == Frecuencia.QUINCENAL,
                    onClick = { vm.cambiarFrecuencia(Frecuencia.QUINCENAL) },
                    texto = "Quincenal"
                )
            }
        }

        CampoTexto(
            valor = form.diaVencimiento,
            onCambio = vm::cambiarDia,
            etiqueta = if (form.frecuencia == Frecuencia.QUINCENAL) {
                "Primer día del mes en que vence (1–15)"
            } else {
                "Día de vencimiento (1–31)"
            },
            teclado = KeyboardType.Number,
            ayuda = if (form.frecuencia == Frecuencia.QUINCENAL) {
                "Vence otra vez 15 días después"
            } else {
                null
            }
        )

        SelectorCategoria(categorias, form.categoriaId, vm::cambiarCategoria, vm::crearCategoria)

        form.error?.let { MensajeError(it) }
    }
}
