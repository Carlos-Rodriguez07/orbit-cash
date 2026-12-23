package kinox.orbitcash.ui.deuda

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.format.DateTimeFormatter
import java.util.Locale
import kinox.orbitcash.data.AppDatabase
import kinox.orbitcash.data.entity.Deuda
import kinox.orbitcash.domain.Dinero
import kinox.orbitcash.ui.components.BloquePlegable
import kinox.orbitcash.ui.components.BotonTexto
import kinox.orbitcash.ui.components.CampoTexto
import kinox.orbitcash.ui.components.DialogoApp
import kinox.orbitcash.ui.components.DivisorFila
import kinox.orbitcash.ui.components.EstadoVacio
import kinox.orbitcash.ui.components.FilaEnlace
import kinox.orbitcash.ui.components.FilaLista
import kinox.orbitcash.ui.components.MontoGrande
import kinox.orbitcash.ui.components.PantallaApp
import kinox.orbitcash.ui.components.SuperficiePlana
import kinox.orbitcash.ui.components.TextoDetalle
import kinox.orbitcash.ui.components.TextoDialogo
import kinox.orbitcash.ui.components.TextoMonto
import kinox.orbitcash.ui.components.estaDesplazada
import kinox.orbitcash.ui.components.rellenoLista
import kinox.orbitcash.ui.components.visualDeCategoria
import kinox.orbitcash.ui.theme.EstilosTexto
import kinox.orbitcash.ui.theme.LocalTokens

@Composable
fun DeudasScreen(
    onNueva: () -> Unit,
    onEditar: (Long) -> Unit,
    vm: DeudasViewModel = viewModel(factory = DeudasViewModel.Factory)
) {
    val estado by vm.uiState.collectAsStateWithLifecycle()
    var aReactivarConSaldo by remember { mutableStateOf<Deuda?>(null) }
    var inactivasVisibles by rememberSaveable { mutableStateOf(false) }
    val lista = rememberLazyListState()

    PantallaApp(
        titulo = "Deudas",
        conVidrio = lista.estaDesplazada()
    ) { relleno ->
        LazyColumn(
            state = lista,
            modifier = Modifier.fillMaxSize(),
            contentPadding = rellenoLista(relleno),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (estado.deudas.isNotEmpty()) {
                item(key = "monto") {
                    MontoGrande(
                        "Debes en total",
                        estado.totalCentavos,
                        "${Dinero.formatear(estado.minimoAlMesCentavos)} al mes en pagos mínimos"
                    )
                }
                item(key = "deudas") {
                    SuperficiePlana(Modifier.fillMaxWidth(), relleno = PaddingValues()) {
                        estado.deudas.forEachIndexed { i, deuda ->
                            key(deuda.deuda.id) {
                                if (i > 0) DivisorFila()
                                FilaDeuda(deuda, onClick = { onEditar(deuda.deuda.id) })
                            }
                        }
                    }
                }
            } else if (!estado.cargando) {
                item(key = "vacio") {
                    EstadoVacio(
                        Icons.Outlined.CreditCard,
                        "No tienes deudas activas",
                        "Si debes una tarjeta o un préstamo, agrégalo para no perder la fecha de pago.",
                        accion = "Agregar deuda",
                        onAccion = onNueva,
                        modifier = if (estado.inactivas.isEmpty()) Modifier.fillParentMaxHeight(0.7f) else Modifier
                    )
                }
            }

            if (estado.inactivas.isNotEmpty()) {
                item {
                    BloqueInactivas(
                        deudas = estado.inactivas,
                        visibles = inactivasVisibles,
                        onAlternar = { inactivasVisibles = !inactivasVisibles },
                        onReactivar = { deuda ->
                            // Una deuda saldada necesita un saldo nuevo para volver a estar activa.
                            if (deuda.saldoCentavos > 0) vm.reactivar(deuda)
                            else aReactivarConSaldo = deuda
                        }
                    )
                }
            }
        }
    }

    aReactivarConSaldo?.let { deuda ->
        DialogoNuevoSaldo(
            deuda = deuda,
            onCancelar = { aReactivarConSaldo = null },
            onConfirmar = { saldo ->
                vm.reactivarConSaldo(deuda, saldo)
                aReactivarConSaldo = null
            }
        )
    }
}

private val formatoFecha = DateTimeFormatter.ofPattern("d MMM", Locale("es"))

@Composable
private fun FilaDeuda(item: DeudaConPago, onClick: () -> Unit) {
    val t = LocalTokens.current
    val fecha = item.proximoPago.format(formatoFecha).replace(".", "")
    FilaEnlace(
        visual = visualDeCategoria(AppDatabase.CATEGORIA_DEUDAS),
        titulo = item.deuda.nombre,
        detalle = if (item.vencida) "Venció el $fecha" else "Próximo pago: $fecha",
        onClick = onClick,
        etiquetaClic = "Editar",
        colorDetalle = if (item.vencida) t.textoPrincipal else t.textoSecundario
    ) {
        Column(horizontalAlignment = Alignment.End) {
            TextoMonto(Dinero.formatear(item.deuda.saldoCentavos), estilo = EstilosTexto.montoFila.copy(fontSize = 18.sp))
            TextoDetalle("Mínimo ${Dinero.formatear(item.deuda.pagoMinimoCentavos)}")
        }
    }
}

@Composable
private fun BloqueInactivas(
    deudas: List<Deuda>,
    visibles: Boolean,
    onAlternar: () -> Unit,
    onReactivar: (Deuda) -> Unit
) {
    BloquePlegable("Saldadas y ocultas (${deudas.size})", visibles, onAlternar) {
        deudas.forEach { deuda ->
            key(deuda.id) {
                DivisorFila()
                FilaDeudaInactiva(deuda, onReactivar = { onReactivar(deuda) })
            }
        }
    }
}

@Composable
private fun FilaDeudaInactiva(deuda: Deuda, onReactivar: () -> Unit) {
    FilaLista(
        visual = visualDeCategoria(AppDatabase.CATEGORIA_DEUDAS),
        titulo = deuda.nombre,
        detalle = { TextoDetalle(if (deuda.saldoCentavos > 0) "Oculta" else "Saldada") }
    ) {
        Column(horizontalAlignment = Alignment.End) {
            TextoMonto(Dinero.formatear(deuda.saldoCentavos))
            BotonTexto("Reactivar", onReactivar)
        }
    }
}

@Composable
private fun DialogoNuevoSaldo(
    deuda: Deuda,
    onCancelar: () -> Unit,
    onConfirmar: (Long) -> Unit
) {
    var saldo by rememberSaveable { mutableStateOf("") }
    val centavos = Dinero.aCentavos(saldo)
    DialogoApp(
        titulo = "Reactivar deuda",
        textoConfirmar = "Reactivar",
        onConfirmar = { centavos?.let(onConfirmar) },
        onCancelar = onCancelar,
        confirmarHabilitado = centavos != null
    ) {
        TextoDialogo(
            "\"${deuda.nombre}\" está saldada. Escribe su nuevo saldo para reactivarla."
        )
        CampoTexto(
            valor = saldo,
            onCambio = { saldo = it },
            etiqueta = "Nuevo saldo",
            prefijo = "$",
            teclado = KeyboardType.Decimal
        )
    }
}
