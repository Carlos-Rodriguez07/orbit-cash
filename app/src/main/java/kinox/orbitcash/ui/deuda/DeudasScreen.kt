package kinox.orbitcash.ui.deuda

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kinox.orbitcash.data.AppDatabase
import kinox.orbitcash.data.entity.Deuda
import kinox.orbitcash.domain.Dinero
import kinox.orbitcash.ui.components.BloquePlegable
import kinox.orbitcash.ui.components.CampoTexto
import kinox.orbitcash.ui.components.ChipAccion
import kinox.orbitcash.ui.components.DialogoVidrio
import kinox.orbitcash.ui.components.DivisorFila
import kinox.orbitcash.ui.components.EstadoVacio
import kinox.orbitcash.ui.components.FabVidrio
import kinox.orbitcash.ui.components.FilaLista
import kinox.orbitcash.ui.components.MontoAnimado
import kinox.orbitcash.ui.components.PantallaApp
import kinox.orbitcash.ui.components.SuperficiePlana
import kinox.orbitcash.ui.components.SuperficieVidrio
import kinox.orbitcash.ui.components.TextoDetalle
import kinox.orbitcash.ui.components.TextoMonto
import kinox.orbitcash.ui.components.estaDesplazada
import kinox.orbitcash.ui.components.rellenoLista
import kinox.orbitcash.ui.components.visualDeCategoria
import kinox.orbitcash.ui.theme.EstilosTexto
import kinox.orbitcash.ui.theme.LocalTokens

@Composable
fun DeudasScreen(
    onVolver: (() -> Unit)? = null,
    onEditar: (Long) -> Unit,
    vm: DeudasViewModel = viewModel(factory = DeudasViewModel.Factory)
) {
    val estado by vm.uiState.collectAsStateWithLifecycle()
    var aArchivar by remember { mutableStateOf<Deuda?>(null) }
    var aReactivarConSaldo by remember { mutableStateOf<Deuda?>(null) }
    var inactivasVisibles by rememberSaveable { mutableStateOf(false) }
    val lista = rememberLazyListState()

    PantallaApp(
        titulo = "Deudas",
        onVolver = onVolver,
        conVidrio = lista.estaDesplazada()
    ) { relleno ->
        LazyColumn(
            state = lista,
            modifier = Modifier.fillMaxSize(),
            contentPadding = rellenoLista(relleno),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (estado.deudas.isNotEmpty()) {
                item { ResumenDeudas(estado.deudas.sumOf { it.saldoCentavos }) }
                item {
                    SuperficiePlana(Modifier.fillMaxWidth(), relleno = PaddingValues()) {
                        estado.deudas.forEachIndexed { i, deuda ->
                            key(deuda.id) {
                                if (i > 0) DivisorFila()
                                FilaDeuda(
                                    deuda,
                                    onClick = { onEditar(deuda.id) },
                                    onArchivar = { aArchivar = deuda }
                                )
                            }
                        }
                    }
                }
            } else if (!estado.cargando) {
                item { EstadoVacio(Icons.Outlined.CreditCard, "No tienes deudas activas") }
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

    aArchivar?.let { deuda ->
        DialogoVidrio(
            titulo = "¿Ocultar deuda?",
            textoConfirmar = "Ocultar",
            onConfirmar = { vm.archivar(deuda); aArchivar = null },
            onCancelar = { aArchivar = null }
        ) {
            Text(
                "\"${deuda.nombre}\" dejará de aparecer en los próximos pagos. " +
                    "Sus pagos se conservan y podrás reactivarla desde «Saldadas y ocultas».",
                style = EstilosTexto.cuerpo
            )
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

@Composable
private fun ResumenDeudas(totalCentavos: Long) {
    SuperficieVidrio(Modifier.fillMaxWidth()) {
        TextoDetalle("Total adeudado")
        MontoAnimado(
            Dinero.formatear(totalCentavos),
            color = LocalTokens.current.textoPrincipal,
            estilo = EstilosTexto.montoFormulario
        )
    }
}

@Composable
private fun FilaDeuda(deuda: Deuda, onClick: () -> Unit, onArchivar: () -> Unit) {
    val fechas = buildString {
        append("Pago día ").append(deuda.diaPago)
        deuda.diaCorte?.let { append(" · Corte día ").append(it) }
    }
    FilaLista(
        visual = visualDeCategoria(AppDatabase.CATEGORIA_DEUDAS),
        titulo = deuda.nombre,
        modifier = Modifier.clickable(onClickLabel = "Editar", role = Role.Button, onClick = onClick),
        detalle = {
            TextoDetalle(fechas)
            TextoDetalle("Mínimo ${Dinero.formatear(deuda.pagoMinimoCentavos)}")
        }
    ) {
        Column(horizontalAlignment = Alignment.End) {
            TextoMonto(Dinero.formatear(deuda.saldoCentavos), estilo = EstilosTexto.montoFila)
            ChipAccion("Ocultar", onArchivar, destacado = false)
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
            ChipAccion("Reactivar", onReactivar)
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
    DialogoVidrio(
        titulo = "Reactivar deuda",
        textoConfirmar = "Reactivar",
        onConfirmar = { centavos?.let(onConfirmar) },
        onCancelar = onCancelar,
        confirmarHabilitado = centavos != null
    ) {
        Text(
            "\"${deuda.nombre}\" está saldada. Escribe su nuevo saldo para reactivarla.",
            style = EstilosTexto.cuerpo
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
