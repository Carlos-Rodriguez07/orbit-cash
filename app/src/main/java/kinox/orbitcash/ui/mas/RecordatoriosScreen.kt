package kinox.orbitcash.ui.mas

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kinox.orbitcash.ui.components.BotonSecundario
import kinox.orbitcash.ui.components.EtiquetaCampo
import kinox.orbitcash.ui.components.FilaInterruptor
import kinox.orbitcash.ui.components.FormaTarjeta
import kinox.orbitcash.ui.components.Opciones
import kinox.orbitcash.ui.components.PantallaApp
import kinox.orbitcash.ui.components.TextoDetalle
import kinox.orbitcash.ui.components.estaDesplazada
import kinox.orbitcash.ui.components.rellenoLista
import kinox.orbitcash.ui.components.rememberPedirPermisoAvisos
import kinox.orbitcash.ui.theme.LocalTokens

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
                    FilaInterruptor(
                        "Avisarme de mis pagos", "Antes de que venzan y si se te pasó alguno.", r.activos
                    ) { activar ->
                        vm.cambiar(r.copy(activos = activar))
                        if (activar && !permitidos) pedirPermiso()
                    }
                }
                if (r.activos && !permitidos) {
                    item {
                        SinPermiso(
                            onPermitir = {
                                context.startActivity(
                                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                )
                            }
                        )
                    }
                }
                if (r.activos) {
                    item {
                        GrupoDeOpciones("¿Cuándo empezar a avisarte?", DiasAntes, r.diasAntes, ::textoDiasAntes) {
                            vm.cambiar(r.copy(diasAntes = it))
                        }
                    }
                    item {
                        GrupoDeOpciones("¿A qué hora?", Horas, r.hora, ::textoHora) { vm.cambiar(r.copy(hora = it)) }
                    }
                    item {
                        TextoDetalle(
                            "El aviso puede llegar un poco después de la hora si el teléfono está ahorrando batería.",
                            color = LocalTokens.current.sobreLuz
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SinPermiso(onPermitir: () -> Unit) {
    val t = LocalTokens.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(FormaTarjeta)
            .background(t.superficiePlana)
            .border(1.dp, t.alerta, FormaTarjeta)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = t.alerta, modifier = Modifier.size(22.dp))
            TextoDetalle(
                "Tu teléfono no deja que OrbitCash muestre notificaciones, así que no te llegarán.",
                color = t.textoPrincipal
            )
        }
        BotonSecundario("Permitirlas en los ajustes", onPermitir, Modifier.fillMaxWidth(), destacado = true)
    }
}

@Composable
private fun GrupoDeOpciones(
    titulo: String,
    valores: List<Int>,
    elegido: Int,
    texto: (Int) -> String,
    onElegir: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        EtiquetaCampo(titulo)
        Opciones(valores, elegido, texto, onElegir, columnas = 3)
    }
}
