package com.carlos.gastosquincena.ui.respaldo

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.carlos.gastosquincena.ui.components.BotonPrincipal
import com.carlos.gastosquincena.ui.components.MensajeError
import com.carlos.gastosquincena.ui.components.PantallaApp
import com.carlos.gastosquincena.ui.components.SuperficiePlana
import com.carlos.gastosquincena.ui.components.TextoDetalle
import com.carlos.gastosquincena.ui.components.estaDesplazada
import com.carlos.gastosquincena.ui.components.rellenoLista
import com.carlos.gastosquincena.ui.theme.EstilosTexto
import com.carlos.gastosquincena.ui.theme.LocalTokens
import java.time.LocalDate

@Composable
fun RespaldoScreen(
    onVolver: () -> Unit,
    vm: RespaldoViewModel = viewModel(factory = RespaldoViewModel.Factory)
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val elegirDestino = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { destino -> destino?.let(vm::exportar) }
    val lista = rememberLazyListState()
    PantallaApp(titulo = "Respaldo", onVolver = onVolver, conVidrio = lista.estaDesplazada()) { relleno ->
        LazyColumn(
            state = lista,
            modifier = Modifier.fillMaxSize(),
            contentPadding = rellenoLista(relleno),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SuperficiePlana(Modifier.fillMaxWidth()) {
                    Text("Guarda una copia de tus datos", style = EstilosTexto.cuerpo)
                    TextoDetalle("Te sirve si pierdes o cambias el teléfono, o si desinstalas la app.")
                }
            }
            item {
                BotonPrincipal(
                    if (estado == EstadoRespaldo.GUARDANDO) "Guardando…" else "Guardar una copia",
                    onClick = { elegirDestino.launch("orbitcash-${LocalDate.now()}.db") },
                    modifier = Modifier.fillMaxWidth(),
                    habilitado = estado != EstadoRespaldo.GUARDANDO
                )
            }
            when (estado) {
                EstadoRespaldo.GUARDADO -> item {
                    TextoDetalle("Copia guardada.", color = LocalTokens.current.ingreso)
                }
                EstadoRespaldo.ERROR -> item {
                    MensajeError("No se pudo guardar la copia. Si quedó un archivo, bórralo: está incompleto.")
                }
                else -> Unit
            }
            item {
                TextoDetalle(
                    "Guárdala fuera del teléfono, por ejemplo en Drive. No tiene contraseña: " +
                        "quien abra el archivo puede ver tus datos."
                )
            }
        }
    }
}
