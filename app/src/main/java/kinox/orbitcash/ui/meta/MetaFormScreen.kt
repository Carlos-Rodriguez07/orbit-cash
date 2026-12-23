package kinox.orbitcash.ui.meta

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kinox.orbitcash.domain.Dinero
import kinox.orbitcash.ui.components.AccionDeFormulario
import kinox.orbitcash.ui.components.Campo
import kinox.orbitcash.ui.components.CampoTexto
import kinox.orbitcash.ui.components.DialogoApp
import kinox.orbitcash.ui.components.EtiquetaCampo
import kinox.orbitcash.ui.components.FormularioApp
import kinox.orbitcash.ui.components.MensajeError
import kinox.orbitcash.ui.components.Opciones
import kinox.orbitcash.ui.components.RejillaIconos
import kinox.orbitcash.ui.components.TextoDetalle
import kinox.orbitcash.ui.components.TextoDialogo
import kinox.orbitcash.ui.components.en
import kinox.orbitcash.ui.components.general

@Composable
fun MetaFormScreen(
    onVolver: () -> Unit,
    vm: MetaFormViewModel = viewModel(factory = MetaFormViewModel.Factory)
) {
    val form by vm.form.collectAsStateWithLifecycle()
    var confirmarEliminar by remember { mutableStateOf(false) }

    LaunchedEffect(form.guardado) {
        if (form.guardado) onVolver()
    }

    FormularioApp(
        titulo = if (vm.esEdicion) "Editar meta" else "Nueva meta",
        onVolver = onVolver,
        onGuardar = vm::guardar,
        guardarHabilitado = !form.cargando && !form.guardando,
        sobreGuardar = {
            if (vm.esEdicion && !form.cargando) {
                if (form.saldoCentavos == 0L) {
                    AccionDeFormulario("Eliminar meta", Icons.Outlined.DeleteOutline) { confirmarEliminar = true }
                } else {
                    Box(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 12.dp), contentAlignment = Alignment.Center) {
                        TextoDetalle("Para eliminarla, retira antes su saldo de ${Dinero.formatear(form.saldoCentavos)}.")
                    }
                }
            }
        }
    ) {
        CampoTexto(
            valor = form.nombre,
            onCambio = vm::cambiarNombre,
            etiqueta = "Nombre",
            placeholder = "Ej. Laptop, fondo de emergencia…",
            error = form.error.en(Campo.NOMBRE)
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            EtiquetaCampo("Límite")
            Opciones(listOf(true, false), form.conLimite, { if (it) "Monto objetivo" else "Sin límite" }, vm::cambiarConLimite)
        }

        if (form.conLimite) {
            CampoTexto(
                valor = form.objetivo,
                onCambio = vm::cambiarObjetivo,
                etiqueta = "Monto objetivo",
                prefijo = "$",
                teclado = KeyboardType.Decimal,
                error = form.error.en(Campo.MONTO)
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            EtiquetaCampo("Ícono")
            RejillaIconos(seleccionado = form.icono, onSeleccionar = vm::cambiarIcono)
        }

        form.error.general?.let { MensajeError(it) }
    }

    if (confirmarEliminar) {
        DialogoApp(
            titulo = "¿Eliminar meta?",
            textoConfirmar = "Eliminar",
            onConfirmar = { confirmarEliminar = false; vm.eliminar() },
            onCancelar = { confirmarEliminar = false },
            borra = true
        ) {
            TextoDialogo("\"${form.nombre}\" se elimina. Sus aportes y retiros siguen en tus registros.")
        }
    }
}
