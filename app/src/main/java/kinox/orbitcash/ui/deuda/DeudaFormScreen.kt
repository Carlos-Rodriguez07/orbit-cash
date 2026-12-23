package kinox.orbitcash.ui.deuda

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kinox.orbitcash.ui.components.AccionDeFormulario
import kinox.orbitcash.ui.components.Campo
import kinox.orbitcash.ui.components.CampoTexto
import kinox.orbitcash.ui.components.DialogoApp
import kinox.orbitcash.ui.components.FormularioApp
import kinox.orbitcash.ui.components.MensajeError
import kinox.orbitcash.ui.components.TextoDialogo
import kinox.orbitcash.ui.components.en
import kinox.orbitcash.ui.components.general

@Composable
fun DeudaFormScreen(
    onVolver: () -> Unit,
    vm: DeudaFormViewModel = viewModel(factory = DeudaFormViewModel.Factory)
) {
    val form by vm.form.collectAsStateWithLifecycle()
    var confirmarOcultar by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(form.guardado) {
        if (form.guardado) onVolver()
    }

    FormularioApp(
        titulo = if (vm.esEdicion) "Editar deuda" else "Nueva deuda",
        onVolver = onVolver,
        onGuardar = vm::guardar,
        guardarHabilitado = !form.cargando && !form.guardando,
        sobreGuardar = {
            if (vm.esEdicion && !form.cargando) {
                AccionDeFormulario("Ocultar deuda", Icons.Outlined.VisibilityOff) { confirmarOcultar = true }
            }
        }
    ) {
        CampoTexto(
            form.nombre, vm::cambiarNombre, "Nombre",
            placeholder = "Ej. Tarjeta BAC", error = form.error.en(Campo.NOMBRE)
        )
        CampoTexto(
            form.saldo, vm::cambiarSaldo, "Saldo actual",
            prefijo = "$", teclado = KeyboardType.Decimal, error = form.error.en(Campo.MONTO)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CampoTexto(
                form.pagoMinimo, vm::cambiarPagoMinimo, "Pago mínimo", Modifier.weight(1f),
                prefijo = "$", teclado = KeyboardType.Decimal, error = form.error.en(Campo.PAGO_MINIMO)
            )
            CampoTexto(
                form.tasaAnual, vm::cambiarTasaAnual, "Interés anual", Modifier.weight(1f),
                placeholder = "0", sufijo = "%", teclado = KeyboardType.Decimal, error = form.error.en(Campo.INTERES)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CampoTexto(
                form.diaPago, vm::cambiarDiaPago, "Día de pago (1–31)", Modifier.weight(1f),
                placeholder = "Ej. 29", teclado = KeyboardType.Number, error = form.error.en(Campo.DIA)
            )
            CampoTexto(
                form.diaCorte, vm::cambiarDiaCorte, "Día de corte", Modifier.weight(1f),
                placeholder = "Ej. 5", teclado = KeyboardType.Number,
                ayuda = "Opcional, para tarjetas", error = form.error.en(Campo.DIA_CORTE)
            )
        }
        form.error.general?.let { MensajeError(it) }
    }

    if (confirmarOcultar) {
        DialogoApp(
            titulo = "¿Ocultar deuda?",
            textoConfirmar = "Ocultar",
            onConfirmar = { confirmarOcultar = false; vm.ocultar() },
            onCancelar = { confirmarOcultar = false }
        ) {
            TextoDialogo(
                "\"${form.nombre}\" dejará de aparecer en los próximos pagos. " +
                    "Sus pagos se conservan y podrás reactivarla desde «Saldadas y ocultas»."
            )
        }
    }
}
