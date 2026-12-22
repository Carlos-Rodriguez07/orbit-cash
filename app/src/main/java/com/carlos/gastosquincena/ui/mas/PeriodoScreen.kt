package com.carlos.gastosquincena.ui.mas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.carlos.gastosquincena.ui.components.CampoTexto
import com.carlos.gastosquincena.ui.components.ChipSeleccion
import com.carlos.gastosquincena.ui.components.EtiquetaCampo
import com.carlos.gastosquincena.ui.components.FormularioApp
import com.carlos.gastosquincena.ui.components.MensajeError
import com.carlos.gastosquincena.ui.components.TextoDetalle
import java.time.LocalDate

@Composable
fun PeriodoScreen(
    onVolver: () -> Unit,
    vm: PeriodoViewModel = viewModel(factory = PeriodoViewModel.Factory)
) {
    val form by vm.form.collectAsStateWithLifecycle()

    LaunchedEffect(form.guardado) {
        if (form.guardado) onVolver()
    }

    FormularioApp(
        titulo = "Periodo",
        onVolver = onVolver,
        onGuardar = vm::guardar,
        guardarHabilitado = !form.cargando && form.tipo != null
    ) {
        if (!form.cargando) {
            CamposPeriodo(form, vm::cambiar)
            TextoDetalle("Cambiarlo no borra ni modifica tus datos, solo cómo se agrupan.")
        }
    }
}

/** ¿Cada cuánto cobras y qué días? */
@Composable
fun CamposPeriodo(form: PeriodoForm, onCambio: (PeriodoForm) -> Unit) {
    fun dia(texto: String) = texto.filter { it in '0'..'9' }.take(2)

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column {
            EtiquetaCampo("¿Cada cuánto cobras?")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChipSeleccion(!form.mensual, { onCambio(form.copy(mensual = false)) }, "Cada quincena")
                ChipSeleccion(form.mensual, { onCambio(form.copy(mensual = true)) }, "Cada mes")
            }
        }
        if (form.mensual) {
            CampoTexto(
                form.diaPago, { onCambio(form.copy(diaPago = dia(it))) }, "Día de pago", teclado = KeyboardType.Number
            )
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CampoTexto(
                    form.primerPago, { onCambio(form.copy(primerPago = dia(it))) }, "Primer pago",
                    Modifier.weight(1f), teclado = KeyboardType.Number
                )
                CampoTexto(
                    form.segundoPago, { onCambio(form.copy(segundoPago = dia(it))) }, "Segundo pago",
                    Modifier.weight(1f), teclado = KeyboardType.Number
                )
            }
        }
        TextoDetalle(
            "Del 28 en adelante cuenta como el último día del mes. Si el pago cae en fin de semana, " +
                "el periodo empieza el viernes anterior."
        )
        form.rangoActual(LocalDate.now())?.let { TextoDetalle("Tu periodo actual: $it") }
        form.error?.let { MensajeError(it) }
    }
}
