package kinox.orbitcash.ui.obligacion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import kinox.orbitcash.data.entity.Frecuencia
import kinox.orbitcash.ui.components.AccionDeFormulario
import kinox.orbitcash.ui.components.Campo
import kinox.orbitcash.ui.components.CampoTexto
import kinox.orbitcash.ui.components.DialogoApp
import kinox.orbitcash.ui.components.EtiquetaCampo
import kinox.orbitcash.ui.components.FormularioApp
import kinox.orbitcash.ui.components.MensajeError
import kinox.orbitcash.ui.components.Opciones
import kinox.orbitcash.ui.components.SelectorCategoria
import kinox.orbitcash.ui.components.TextoDialogo
import kinox.orbitcash.ui.components.en
import kinox.orbitcash.ui.components.general

@Composable
fun ObligacionFormScreen(
    onVolver: () -> Unit,
    vm: ObligacionFormViewModel = viewModel(factory = ObligacionFormViewModel.Factory)
) {
    val form by vm.form.collectAsStateWithLifecycle()
    val categorias by vm.categorias.collectAsStateWithLifecycle()

    var confirmarOcultar by rememberSaveable { mutableStateOf(false) }
    val quincenal = form.frecuencia == Frecuencia.QUINCENAL

    LaunchedEffect(form.guardado) {
        if (form.guardado) onVolver()
    }

    FormularioApp(
        titulo = if (vm.esEdicion) "Editar pago fijo" else "Nuevo pago fijo",
        onVolver = onVolver,
        onGuardar = vm::guardar,
        guardarHabilitado = !form.cargando && !form.guardando,
        sobreGuardar = {
            if (vm.esEdicion && !form.cargando) {
                AccionDeFormulario("Ocultar pago fijo", Icons.Outlined.VisibilityOff) { confirmarOcultar = true }
            }
        }
    ) {
        CampoTexto(
            form.nombre, vm::cambiarNombre, "Nombre",
            placeholder = "Ej. Internet, cuota universidad…", error = form.error.en(Campo.NOMBRE)
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            EtiquetaCampo("Frecuencia")
            Opciones(
                valores = Frecuencia.entries,
                elegido = form.frecuencia,
                texto = { if (it == Frecuencia.MENSUAL) "Mensual" else "Quincenal" },
                onElegir = vm::cambiarFrecuencia
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CampoTexto(
                form.monto, vm::cambiarMonto, "Monto", Modifier.weight(1f),
                prefijo = "$", teclado = KeyboardType.Decimal, error = form.error.en(Campo.MONTO)
            )
            CampoTexto(
                form.diaVencimiento, vm::cambiarDia,
                if (quincenal) "Primer día (1–15)" else "Vence el día (1–31)", Modifier.weight(1f),
                placeholder = if (quincenal) "Ej. 5" else "Ej. 18", teclado = KeyboardType.Number,
                ayuda = if (quincenal) "Y otra vez 15 días después" else null, error = form.error.en(Campo.DIA)
            )
        }
        SelectorCategoria(
            categorias, form.categoriaId, vm::cambiarCategoria, vm::crearCategoria,
            error = form.error.en(Campo.CATEGORIA)
        )
        form.error.general?.let { MensajeError(it) }
    }

    if (confirmarOcultar) {
        DialogoApp(
            titulo = "¿Ocultar pago fijo?",
            textoConfirmar = "Ocultar",
            onConfirmar = { confirmarOcultar = false; vm.ocultar() },
            onCancelar = { confirmarOcultar = false }
        ) {
            TextoDialogo(
                "\"${form.nombre}\" dejará de aparecer en los próximos pagos. " +
                    "Los pagos ya registrados se conservan y podrás reactivarlo desde «Ocultos»."
            )
        }
    }
}
