package kinox.orbitcash.ui.mas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import kinox.orbitcash.ui.components.CampoTexto
import kinox.orbitcash.ui.components.ErrorDeCampo
import kinox.orbitcash.ui.components.EtiquetaCampo
import kinox.orbitcash.ui.components.FormularioApp
import kinox.orbitcash.ui.components.Opciones
import kinox.orbitcash.ui.components.SuperficiePlana
import kinox.orbitcash.ui.components.TextoDetalle
import kinox.orbitcash.ui.theme.EstilosTexto
import kinox.orbitcash.ui.theme.LocalTokens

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
            TextoDetalle(
                "Cambiarlo no borra ni modifica tus datos, solo cómo se agrupan.", color = LocalTokens.current.sobreLuz
            )
        }
    }
}

/** ¿Cada cuánto cobras y qué días? */
@Composable
fun CamposPeriodo(form: PeriodoForm, onCambio: (PeriodoForm) -> Unit) {
    fun dia(texto: String) = texto.filter { it in '0'..'9' }.take(2)

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            EtiquetaCampo("¿Cada cuánto cobras?")
            Opciones(
                valores = listOf(false, true),
                elegido = form.mensual,
                texto = { if (it) "Cada mes" else "Cada quincena" },
                onElegir = { onCambio(form.copy(mensual = it)) }
            )
        }
        if (form.mensual) {
            CampoTexto(
                form.diaPago, { onCambio(form.copy(diaPago = dia(it))) }, "Día de pago", teclado = KeyboardType.Number
            )
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
        form.error?.let { ErrorDeCampo(it) }
        form.rangoActual(LocalDate.now())?.let { rango ->
            SuperficiePlana(Modifier.fillMaxWidth(), relleno = PaddingValues(horizontal = 20.dp, vertical = 14.dp)) {
                TextoDetalle("Tu periodo actual")
                Text(
                    rango,
                    style = EstilosTexto.montoFila.copy(fontSize = 18.sp),
                    color = LocalTokens.current.textoPrincipal
                )
            }
        }
        TextoDetalle(
            "Del 28 en adelante cuenta como el último día del mes. Si el pago cae en fin de semana, " +
                "el periodo empieza el viernes anterior.",
            color = LocalTokens.current.sobreLuz
        )
    }
}
