package com.carlos.gastosquincena.ui.meta

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.carlos.gastosquincena.domain.Dinero
import com.carlos.gastosquincena.ui.components.BotonSecundario
import com.carlos.gastosquincena.ui.components.CampoTexto
import com.carlos.gastosquincena.ui.components.ChipSeleccion
import com.carlos.gastosquincena.ui.components.DialogoVidrio
import com.carlos.gastosquincena.ui.components.EtiquetaCampo
import com.carlos.gastosquincena.ui.components.FormularioApp
import com.carlos.gastosquincena.ui.components.MensajeError
import com.carlos.gastosquincena.ui.components.RejillaIconos
import com.carlos.gastosquincena.ui.components.TextoDetalle
import com.carlos.gastosquincena.ui.theme.EstilosTexto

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
        guardarHabilitado = !form.cargando && !form.guardando
    ) {
        CampoTexto(
            valor = form.nombre,
            onCambio = vm::cambiarNombre,
            etiqueta = "Nombre",
            placeholder = "Ej. Laptop, fondo de emergencia…"
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            EtiquetaCampo("Límite")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChipSeleccion(form.conLimite, { vm.cambiarConLimite(true) }, "Monto objetivo")
                ChipSeleccion(!form.conLimite, { vm.cambiarConLimite(false) }, "Sin límite")
            }
        }

        if (form.conLimite) {
            CampoTexto(
                valor = form.objetivo,
                onCambio = vm::cambiarObjetivo,
                etiqueta = "Monto objetivo",
                prefijo = "$",
                teclado = KeyboardType.Decimal
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            EtiquetaCampo("Ícono")
            RejillaIconos(seleccionado = form.icono, onSeleccionar = vm::cambiarIcono)
        }

        form.error?.let { MensajeError(it) }

        if (vm.esEdicion && !form.cargando) {
            BotonSecundario(
                "Eliminar meta",
                { confirmarEliminar = true },
                modifier = Modifier.fillMaxWidth(),
                icono = Icons.Outlined.DeleteOutline,
                habilitado = form.saldoCentavos == 0L
            )
            if (form.saldoCentavos != 0L) {
                TextoDetalle(
                    "Para eliminarla, retira antes su saldo de ${Dinero.formatear(form.saldoCentavos)}."
                )
            }
        }
    }

    if (confirmarEliminar) {
        DialogoVidrio(
            titulo = "¿Eliminar meta?",
            textoConfirmar = "Eliminar",
            onConfirmar = { confirmarEliminar = false; vm.eliminar() },
            onCancelar = { confirmarEliminar = false }
        ) {
            Text(
                "\"${form.nombre}\" se elimina. Sus aportes y retiros siguen en Movimientos.",
                style = EstilosTexto.cuerpo
            )
        }
    }
}
