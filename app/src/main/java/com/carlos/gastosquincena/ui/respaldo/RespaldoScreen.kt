package com.carlos.gastosquincena.ui.respaldo

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.carlos.gastosquincena.MainActivity
import com.carlos.gastosquincena.ui.components.BotonPrincipal
import com.carlos.gastosquincena.ui.components.BotonSecundario
import com.carlos.gastosquincena.ui.components.DialogoVidrio
import com.carlos.gastosquincena.ui.components.MensajeError
import com.carlos.gastosquincena.ui.components.PantallaApp
import com.carlos.gastosquincena.ui.components.SuperficiePlana
import com.carlos.gastosquincena.ui.components.TextoDetalle
import com.carlos.gastosquincena.ui.components.estaDesplazada
import com.carlos.gastosquincena.ui.components.rellenoLista
import com.carlos.gastosquincena.ui.theme.EstilosTexto
import com.carlos.gastosquincena.ui.theme.LocalTokens
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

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
            item {
                SuperficiePlana(Modifier.fillMaxWidth()) {
                    Text("Guarda una copia de tus datos", style = EstilosTexto.cuerpo)
                    TextoDetalle("Te sirve si pierdes o cambias el teléfono, o si desinstalas la app.")
                    TextoDetalle(textoUltimaCopia(estado.ultimaCopia, LocalDate.now()))
                }
            }
            item {
                BotonPrincipal(
                    "Guardar una copia",
                    onClick = { elegirDestino.launch("orbitcash-${LocalDate.now()}.db") },
                    modifier = Modifier.fillMaxWidth(),
                    habilitado = !estado.ocupado
                )
            }
            item {
                BotonSecundario(
                    "Restaurar una copia",
                    // Cualquier tipo: los .db no tienen uno propio y cada app de archivos les da otro.
                    onClick = { elegirCopia.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth(),
                    habilitado = !estado.ocupado
                )
            }
            if (estado.hayCopiaPrevia) {
                item {
                    BotonSecundario(
                        "Volver a los datos anteriores",
                        onClick = vm::elegirCopiaPrevia,
                        modifier = Modifier.fillMaxWidth(),
                        habilitado = !estado.ocupado
                    )
                }
            }
            item {
                BotonSecundario(
                    "Exportar actividad a CSV",
                    onClick = { elegirDestinoCsv.launch("orbitcash-actividad-${LocalDate.now()}.csv") },
                    modifier = Modifier.fillMaxWidth(),
                    habilitado = !estado.ocupado
                )
            }
            estado.mensaje?.let { mensaje ->
                item { TextoDetalle(mensaje, color = LocalTokens.current.ingreso) }
            }
            estado.error?.let { mensaje -> item { MensajeError(mensaje) } }
            item {
                TextoDetalle(
                    "Guarda la copia fuera del teléfono, por ejemplo en Drive. El CSV es para ver tu " +
                        "actividad en Excel o Google Sheets, no para restaurar. Ninguno tiene contraseña: " +
                        "quien abra el archivo puede ver tus datos."
                )
            }
        }
    }

    if (estado.porConfirmar) {
        DialogoVidrio(
            titulo = "¿Reemplazar tus datos?",
            textoConfirmar = "Reemplazar",
            onConfirmar = vm::confirmar,
            onCancelar = vm::cancelar
        ) {
            Text(
                "Todo lo que hay ahora en la app se cambia por lo de la copia, y la app se reinicia. " +
                    "Si te arrepientes, aquí mismo podrás volver a los datos anteriores.",
                style = EstilosTexto.cuerpo
            )
        }
    }
}

/** La base importada se coloca al arrancar, así que hace falta un proceso nuevo y no solo otra pantalla. */
private fun reiniciarApp(context: Context) {
    context.startActivity(Intent.makeRestartActivityTask(Intent(context, MainActivity::class.java).component))
    Runtime.getRuntime().exit(0)
}
