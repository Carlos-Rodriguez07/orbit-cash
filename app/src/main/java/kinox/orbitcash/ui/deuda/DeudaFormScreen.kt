package kinox.orbitcash.ui.deuda

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kinox.orbitcash.ui.components.AccionDeFormulario
import kinox.orbitcash.ui.components.Campo
import kinox.orbitcash.ui.components.CampoTexto
import kinox.orbitcash.ui.components.DialogoApp
import kinox.orbitcash.ui.components.FilaInterruptor
import kinox.orbitcash.ui.components.FormularioApp
import kinox.orbitcash.ui.components.MensajeError
import kinox.orbitcash.ui.components.SuperficiePlana
import kinox.orbitcash.ui.components.TextoDetalle
import kinox.orbitcash.ui.components.TextoDialogo
import kinox.orbitcash.ui.components.TextoMonto
import kinox.orbitcash.ui.components.BarraProgreso
import kinox.orbitcash.ui.components.en
import kinox.orbitcash.ui.components.general
import kinox.orbitcash.ui.components.rememberPedirPermisoAvisos
import kinox.orbitcash.domain.DeudaEnCuotas
import kinox.orbitcash.domain.Dinero
import kinox.orbitcash.ui.theme.EstilosTexto

@Composable
fun DeudaFormScreen(
    onVolver: () -> Unit,
    vm: DeudaFormViewModel = viewModel(factory = DeudaFormViewModel.Factory)
) {
    val form by vm.form.collectAsStateWithLifecycle()
    var confirmarOcultar by rememberSaveable { mutableStateOf(false) }

    // Si no da permiso se deja apagado: un aviso que no llega es peor que ninguno.
    val pedirPermiso = rememberPedirPermisoAvisos(vm::cambiarAvisar)

    LaunchedEffect(form.guardado) {
        if (form.guardado) onVolver()
    }

    FormularioApp(
        titulo = if (vm.esEdicion) "Editar cuotas" else "Nueva deuda",
        onVolver = onVolver,
        onGuardar = vm::guardar,
        guardarHabilitado = !form.cargando && !form.guardando,
        sobreGuardar = {
            if (vm.esEdicion && !form.cargando) {
                AccionDeFormulario("Ocultar", Icons.Outlined.VisibilityOff) { confirmarOcultar = true }
            }
        }
    ) {
        CampoTexto(
            form.nombre, vm::cambiarNombre, "Nombre",
            placeholder = "Ej. Televisor", error = form.error.en(Campo.NOMBRE)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CampoTexto(
                form.meses, vm::cambiarMeses, "¿A cuántos meses?", Modifier.weight(1f),
                placeholder = "Ej. 12", teclado = KeyboardType.Number, error = form.error.en(Campo.MESES)
            )
            CampoTexto(
                form.cuota, vm::cambiarCuota, "Pagas al mes", Modifier.weight(1f),
                prefijo = "$", teclado = KeyboardType.Decimal, error = form.error.en(Campo.MONTO)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CampoTexto(
                form.diaPago, vm::cambiarDiaPago, "Día de pago (1–31)", Modifier.weight(1f),
                placeholder = "Ej. 15", teclado = KeyboardType.Number, error = form.error.en(Campo.DIA)
            )
            CampoTexto(
                form.pagadas, vm::cambiarPagadas, "Cuotas ya pagadas", Modifier.weight(1f),
                placeholder = "0", teclado = KeyboardType.Number, error = form.error.en(Campo.PAGADAS)
            )
        }
        form.cuentas?.let { Cuentas(it) }
        if (form.recordatorios?.activos == false) {
            FilaInterruptor(
                "Avisarme antes de cada pago", "Con una notificación. También avisa de tus pagos fijos.", form.avisar
            ) { activar -> if (activar) pedirPermiso() else vm.cambiarAvisar(false) }
        }
        form.error.general?.let { MensajeError(it) }
    }

    if (confirmarOcultar) {
        DialogoApp(
            titulo = "¿Ocultar estas cuotas?",
            textoConfirmar = "Ocultar",
            onConfirmar = { confirmarOcultar = false; vm.ocultar() },
            onCancelar = { confirmarOcultar = false }
        ) {
            TextoDialogo(
                "\"${form.nombre}\" dejará de aparecer en los próximos pagos. " +
                    "Sus pagos se conservan y podrás reactivarla desde «Terminadas y ocultas»."
            )
        }
    }
}

/** Lo que la app calcula sola con los meses y la cuota. */
@Composable
private fun Cuentas(cuentas: DeudaEnCuotas) {
    SuperficiePlana(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextoDetalle("Total a pagar")
            TextoMonto(
                Dinero.formatear(cuentas.totalCentavos), Modifier.weight(1f).wrapContentWidth(Alignment.End),
                estilo = EstilosTexto.montoFila
            )
        }
        Row(
            Modifier.padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BarraProgreso(cuentas.pagadas.toFloat() / cuentas.deuda.meses, Modifier.weight(1f), alto = 8.dp)
            TextoDetalle("${cuentas.porcentaje} % pagado")
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            TextoDetalle("${cuentas.pagadas} de ${cuentas.deuda.meses} cuotas")
            TextoDetalle("Faltan ${Dinero.formatear(cuentas.faltanCentavos)}")
        }
    }
}
