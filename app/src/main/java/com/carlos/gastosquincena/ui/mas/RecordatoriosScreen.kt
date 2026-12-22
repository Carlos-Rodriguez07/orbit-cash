package com.carlos.gastosquincena.ui.mas

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.carlos.gastosquincena.domain.Recordatorios
import com.carlos.gastosquincena.ui.components.BotonSecundario
import com.carlos.gastosquincena.ui.components.ChipSeleccion
import com.carlos.gastosquincena.ui.components.EtiquetaCampo
import com.carlos.gastosquincena.ui.components.MensajeError
import com.carlos.gastosquincena.ui.components.PantallaApp
import com.carlos.gastosquincena.ui.components.SuperficiePlana
import com.carlos.gastosquincena.ui.components.TextoDetalle
import com.carlos.gastosquincena.ui.components.estaDesplazada
import com.carlos.gastosquincena.ui.components.rellenoLista
import com.carlos.gastosquincena.ui.components.rememberPedirPermisoAvisos
import com.carlos.gastosquincena.ui.theme.EstilosTexto
import com.carlos.gastosquincena.ui.theme.LocalTokens

private val DiasAntes = listOf(0, 1, 2, 3, 5)
private val Horas = listOf(7, 9, 12, 18, 20)

@Composable
fun RecordatoriosScreen(
    onVolver: () -> Unit,
    vm: RecordatoriosViewModel = viewModel(factory = RecordatoriosViewModel.Factory)
) {
    val guardados by vm.recordatorios.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lista = rememberLazyListState()
    var permitidos by remember { mutableStateOf(vm.permitidos()) }
    val pedirPermiso = rememberPedirPermisoAvisos { permitidos = vm.permitidos() }
    // El permiso también puede cambiar en los ajustes del teléfono, fuera de la app.
    LifecycleResumeEffect(Unit) {
        permitidos = vm.permitidos()
        onPauseOrDispose { }
    }

    PantallaApp("Recordatorios", onVolver, conVidrio = lista.estaDesplazada()) { relleno ->
        LazyColumn(
            state = lista,
            modifier = Modifier.fillMaxSize(),
            contentPadding = rellenoLista(relleno),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            guardados?.let { r ->
                item {
                    Interruptor(r.activos) { activar ->
                        vm.cambiar(r.copy(activos = activar))
                        if (activar && !permitidos) pedirPermiso()
                    }
                }
                if (r.activos && !permitidos) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            MensajeError("Tu teléfono no deja que OrbitCash muestre notificaciones, así que no te llegarán.")
                            BotonSecundario(
                                "Permitirlas en los ajustes",
                                onClick = {
                                    context.startActivity(
                                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                if (r.activos) {
                    item {
                        Opciones("¿Cuándo empezar a avisarte?", DiasAntes, r.diasAntes, ::textoDiasAntes) {
                            vm.cambiar(r.copy(diasAntes = it))
                        }
                    }
                    item {
                        Opciones("¿A qué hora?", Horas, r.hora, ::textoHora) { vm.cambiar(r.copy(hora = it)) }
                    }
                    item {
                        TextoDetalle(
                            "El aviso puede llegar un poco después de la hora si el teléfono está ahorrando batería."
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Interruptor(activos: Boolean, onCambio: (Boolean) -> Unit) {
    val t = LocalTokens.current
    SuperficiePlana(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .toggleable(value = activos, role = Role.Switch, onValueChange = onCambio),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text("Avisarme de mis pagos", style = EstilosTexto.cuerpo, color = t.textoPrincipal)
                TextoDetalle("Antes de que venzan y si se te pasó alguno.")
            }
            Switch(
                checked = activos,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(checkedTrackColor = t.acento, checkedThumbColor = t.sobreAcento)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Opciones(
    titulo: String,
    valores: List<Int>,
    elegido: Int,
    texto: (Int) -> String,
    onElegir: (Int) -> Unit
) {
    Column {
        EtiquetaCampo(titulo)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            valores.forEach { valor -> ChipSeleccion(valor == elegido, { onElegir(valor) }, texto(valor)) }
        }
    }
}
