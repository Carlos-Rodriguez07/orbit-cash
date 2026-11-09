package com.carlos.gastosquincena.ui.deuda

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.carlos.gastosquincena.ui.components.CampoTexto
import com.carlos.gastosquincena.ui.components.FormularioApp
import com.carlos.gastosquincena.ui.components.MensajeError

@Composable
fun DeudaFormScreen(
    onVolver: () -> Unit,
    vm: DeudaFormViewModel = viewModel(factory = DeudaFormViewModel.Factory)
) {
    val form by vm.form.collectAsStateWithLifecycle()

    LaunchedEffect(form.guardado) {
        if (form.guardado) onVolver()
    }

    FormularioApp(
        titulo = if (vm.esEdicion) "Editar deuda" else "Nueva deuda",
        onVolver = onVolver,
        onGuardar = vm::guardar,
        guardarHabilitado = !form.cargando && !form.guardando
    ) {
        CampoTexto(
            valor = form.nombre,
            onCambio = vm::cambiarNombre,
            etiqueta = "Nombre",
            placeholder = "Ej. Tarjeta BAC"
        )
        CampoTexto(
            form.saldo,
            vm::cambiarSaldo,
            "Saldo actual",
            prefijo = "$",
            teclado = KeyboardType.Decimal
        )
        CampoTexto(
            form.tasaAnual,
            vm::cambiarTasaAnual,
            "Tasa de interés anual",
            sufijo = "%",
            teclado = KeyboardType.Decimal
        )
        CampoTexto(
            form.pagoMinimo,
            vm::cambiarPagoMinimo,
            "Pago mínimo",
            prefijo = "$",
            teclado = KeyboardType.Decimal
        )
        CampoTexto(
            form.diaPago,
            vm::cambiarDiaPago,
            "Día de pago (1–31)",
            teclado = KeyboardType.Number
        )
        CampoTexto(
            form.diaCorte,
            vm::cambiarDiaCorte,
            "Día de corte (opcional, tarjetas)",
            teclado = KeyboardType.Number
        )
        form.error?.let { MensajeError(it) }
    }
}
