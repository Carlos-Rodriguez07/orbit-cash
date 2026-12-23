package kinox.orbitcash.ui.respaldo

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kinox.orbitcash.MainActivity
import kinox.orbitcash.ui.components.BotonPrincipal
import kinox.orbitcash.ui.components.DialogoApp
import kinox.orbitcash.ui.components.DivisorFila
import kinox.orbitcash.ui.components.FilaEnlace
import kinox.orbitcash.ui.components.MensajeError
import kinox.orbitcash.ui.components.PantallaApp
import kinox.orbitcash.ui.components.SuperficiePlana
import kinox.orbitcash.ui.components.TextoDetalle
import kinox.orbitcash.ui.components.TextoDialogo
import kinox.orbitcash.ui.components.VisualCategoria
import kinox.orbitcash.ui.components.estaDesplazada
import kinox.orbitcash.ui.components.rellenoLista
import kinox.orbitcash.ui.theme.EstilosTexto
import kinox.orbitcash.ui.theme.LocalTokens

private val formatoFecha = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale("es"))

internal fun textoUltimaCopia(fecha: LocalDate?, hoy: LocalDate): String = when (fecha) {
    null -> "Todavía no has guardado ninguna copia."
    hoy -> "Última copia: hoy."
    hoy.minusDays(1) -> "Última copia: ayer."
    else -> "Última copia: ${fecha.format(formatoFecha)}."
}

@Composable
fun RespaldoScreen(
    onVolver: () -> Unit,
    vm: RespaldoViewModel = viewModel(factory = RespaldoViewModel.Factory)
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val elegirDestino = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { destino -> destino?.let(vm::exportar) }
    val elegirDestinoCsv = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { destino -> destino?.let(vm::exportarCsv) }
    val elegirCopia = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { origen -> origen?.let(vm::elegirCopia) }
    val lista = rememberLazyListState()

    LaunchedEffect(estado.reiniciar) {
        if (estado.reiniciar) reiniciarApp(context)
    }

    PantallaApp(titulo = "Respaldo", onVolver = onVolver, conVidrio = lista.estaDesplazada()) { relleno ->
        LazyColumn(
            state = lista,
            modifier = Modifier.fillMaxSize(),
            contentPadding = rellenoLista(relleno),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "guardar") {
                val t = LocalTokens.current
                SuperficiePlana(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column {
                            Text("Guarda una copia de tus datos", style = EstilosTexto.tituloSeccion, color = t.textoPrincipal)
                            TextoDetalle("Te sirve si pierdes o cambias el teléfono, o si desinstalas la app.")
                        }
                        BotonPrincipal(
                            "Guardar una copia",
                            onClick = { elegirDestino.launch("orbitcash-${LocalDate.now()}.db") },
                            modifier = Modifier.fillMaxWidth(),
                            habilitado = !estado.ocupado
                        )
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            estado.mensaje?.let { TextoDetalle(it, color = t.acento) }
                            TextoDetalle(textoUltimaCopia(estado.ultimaCopia, LocalDate.now()))
                        }
                    }
                }
            }
            estado.error?.let { mensaje -> item(key = "error") { MensajeError(mensaje) } }
            item(key = "acciones") {
                SuperficiePlana(Modifier.fillMaxWidth(), relleno = PaddingValues()) {
                    FilaAccion(
                        Icons.Outlined.SettingsBackupRestore, "Restaurar una copia",
                        "Reemplaza los datos que hay en la app", estado.ocupado
                    ) {
                        // Cualquier tipo: los .db no tienen uno propio y cada app de archivos les da otro.
                        elegirCopia.launch(arrayOf("*/*"))
                    }
                    if (estado.hayCopiaPrevia) {
                        DivisorFila()
                        FilaAccion(
                            Icons.Outlined.History, "Volver a los datos anteriores",
                            "Los que había antes de restaurar", estado.ocupado, vm::elegirCopiaPrevia
                        )
                    }
                    DivisorFila()
                    FilaAccion(
                        Icons.Outlined.TableChart, "Exportar actividad a CSV",
                        "Para verla en Excel o Google Sheets", estado.ocupado
                    ) { elegirDestinoCsv.launch("orbitcash-actividad-${LocalDate.now()}.csv") }
                }
            }
            item(key = "nota") {
                TextoDetalle(
                    "Guarda la copia fuera del teléfono, por ejemplo en Drive. Los archivos no tienen " +
                        "contraseña: quien los abra puede ver tus datos."
                )
            }
        }
    }

    if (estado.porConfirmar) {
        DialogoApp(
            titulo = "¿Reemplazar tus datos?",
            textoConfirmar = "Reemplazar",
            onConfirmar = vm::confirmar,
            onCancelar = vm::cancelar
        ) {
            TextoDialogo(
                "Todo lo que hay ahora en la app se cambia por lo de la copia, y la app se reinicia. " +
                    "Si te arrepientes, aquí mismo podrás volver a los datos anteriores."
            )
        }
    }
}

@Composable
private fun FilaAccion(icono: ImageVector, titulo: String, detalle: String, ocupado: Boolean, onClick: () -> Unit) {
    FilaEnlace(VisualCategoria(icono), titulo, detalle, onClick = { if (!ocupado) onClick() })
}

/** La base importada se coloca al arrancar, así que hace falta un proceso nuevo y no solo otra pantalla. */
private fun reiniciarApp(context: Context) {
    context.startActivity(Intent.makeRestartActivityTask(Intent(context, MainActivity::class.java).component))
    Runtime.getRuntime().exit(0)
}
