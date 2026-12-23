package kinox.orbitcash.ui.mas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Save
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import kinox.orbitcash.ui.components.DivisorFila
import kinox.orbitcash.ui.components.FilaEnlace
import kinox.orbitcash.ui.components.PantallaApp
import kinox.orbitcash.ui.components.SuperficiePlana
import kinox.orbitcash.ui.components.TextoDetalle
import kinox.orbitcash.ui.components.VisualCategoria
import kinox.orbitcash.ui.components.estaDesplazada
import kinox.orbitcash.ui.components.rellenoLista
import kinox.orbitcash.ui.respaldo.textoUltimaCopia

@Composable
fun MasScreen(
    onVolver: () -> Unit,
    onAbrirPeriodo: () -> Unit,
    onAbrirPagosFijos: () -> Unit,
    onAbrirRecordatorios: () -> Unit,
    onAbrirRespaldo: () -> Unit,
    onVerTutorial: () -> Unit,
    vm: MasViewModel = viewModel(factory = MasViewModel.Factory)
) {
    val preferencias by vm.preferencias.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lista = rememberLazyListState()

    PantallaApp("Más", onVolver, conVidrio = lista.estaDesplazada()) { relleno ->
        LazyColumn(
            state = lista,
            modifier = Modifier.fillMaxSize(),
            contentPadding = rellenoLista(relleno),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Vacío mientras se leen los ajustes, para no mostrar un instante los que no son.
            preferencias?.let { actuales ->
                item {
                    SuperficiePlana(Modifier.fillMaxWidth(), relleno = PaddingValues()) {
                        FilaAjuste(
                            Icons.Outlined.CalendarMonth, "Periodo", actuales.tipoPeriodo.descripcion(), onAbrirPeriodo
                        )
                        DivisorFila()
                        FilaAjuste(
                            Icons.Outlined.EventRepeat, "Pagos fijos", "Luz, internet, alquiler…", onAbrirPagosFijos
                        )
                        DivisorFila()
                        FilaAjuste(
                            Icons.Outlined.Notifications, "Recordatorios", actuales.recordatorios.descripcion(),
                            onAbrirRecordatorios
                        )
                        DivisorFila()
                        FilaAjuste(
                            Icons.Outlined.Save, "Respaldo",
                            textoUltimaCopia(actuales.ultimoRespaldo?.let(LocalDate::ofEpochDay), LocalDate.now()),
                            onAbrirRespaldo
                        )
                    }
                }
                item {
                    SuperficiePlana(Modifier.fillMaxWidth(), relleno = PaddingValues()) {
                        FilaAjuste(
                            Icons.Outlined.Lightbulb, "Ver tutorial de nuevo", "La bienvenida y las pistas de Inicio"
                        ) {
                            vm.repetirPistas()
                            onVerTutorial()
                        }
                        DivisorFila()
                        FilaAjuste(
                            Icons.AutoMirrored.Outlined.Chat, "Enviar comentario", "Cuéntame qué falla o qué te gustaría"
                        ) { enviarComentario(context) }
                    }
                }
                item {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        TextoDetalle("OrbitCash ${remember { versionDeLaApp(context) }}")
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaAjuste(icono: ImageVector, titulo: String, detalle: String, onClick: () -> Unit) {
    FilaEnlace(VisualCategoria(icono), titulo, detalle, onClick)
}
