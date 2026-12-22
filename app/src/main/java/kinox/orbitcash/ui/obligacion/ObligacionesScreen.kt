package kinox.orbitcash.ui.obligacion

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
import androidx.compose.material.icons.outlined.EventRepeat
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kinox.orbitcash.data.entity.Frecuencia
import kinox.orbitcash.data.entity.Obligacion
import kinox.orbitcash.domain.Dinero
import kinox.orbitcash.ui.components.BloquePlegable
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
import kinox.orbitcash.ui.components.VisualCategoria
import kinox.orbitcash.ui.components.estaDesplazada
import kinox.orbitcash.ui.components.rellenoLista
import kinox.orbitcash.ui.theme.EstilosTexto
import kinox.orbitcash.ui.theme.LocalTokens

/** Una obligación quincenal se paga dos veces al mes. */
private fun Obligacion.centavosAlMes(): Long = when (frecuencia) {
    Frecuencia.MENSUAL -> montoCentavos
    Frecuencia.QUINCENAL -> montoCentavos * 2
}

private fun Obligacion.textoFrecuencia(): String = when (frecuencia) {
    Frecuencia.MENSUAL -> "Mensual · día $diaVencimiento"
    Frecuencia.QUINCENAL -> "Quincenal · días $diaVencimiento y ${diaVencimiento + 15}"
}

@Composable
fun ObligacionesScreen(
    onVolver: (() -> Unit)? = null,
    onNueva: () -> Unit,
    onEditar: (Long) -> Unit,
    vm: ObligacionesViewModel = viewModel(factory = ObligacionesViewModel.Factory)
) {
    val estado by vm.uiState.collectAsStateWithLifecycle()
    var aArchivar by remember { mutableStateOf<Obligacion?>(null) }
    var inactivasVisibles by rememberSaveable { mutableStateOf(false) }
    val lista = rememberLazyListState()

    PantallaApp(
        titulo = "Pagos fijos",
        onVolver = onVolver,
        conVidrio = lista.estaDesplazada(),
        fab = { FabVidrio(Icons.Outlined.Add, "Agregar pago fijo", onNueva) }
    ) { relleno ->
        LazyColumn(
            state = lista,
            modifier = Modifier.fillMaxSize(),
            contentPadding = rellenoLista(relleno),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (estado.obligaciones.isNotEmpty()) {
                item { ResumenObligaciones(estado.obligaciones.sumOf { it.centavosAlMes() }) }
                item {
                    SuperficiePlana(Modifier.fillMaxWidth(), relleno = PaddingValues()) {
                        estado.obligaciones.forEachIndexed { i, obligacion ->
                            key(obligacion.id) {
                                if (i > 0) DivisorFila()
                                FilaObligacion(
                                    obligacion,
                                    onClick = { onEditar(obligacion.id) },
                                    onArchivar = { aArchivar = obligacion }
                                )
                            }
                        }
                    }
                }
            } else if (!estado.cargando) {
                item { EstadoVacio(Icons.Outlined.EventRepeat, "No tienes pagos fijos") }
            }

            if (estado.inactivas.isNotEmpty()) {
                item {
                    BloquePlegable(
                        titulo = "Ocultos (${estado.inactivas.size})",
                        visible = inactivasVisibles,
                        onAlternar = { inactivasVisibles = !inactivasVisibles }
                    ) {
                        estado.inactivas.forEach { obligacion ->
                            key(obligacion.id) {
                                DivisorFila()
                                FilaObligacionInactiva(obligacion, onReactivar = { vm.reactivar(obligacion) })
                            }
                        }
                    }
                }
            }
        }
    }

    aArchivar?.let { obligacion ->
        DialogoVidrio(
            titulo = "¿Ocultar pago fijo?",
            textoConfirmar = "Ocultar",
            onConfirmar = { vm.archivar(obligacion); aArchivar = null },
            onCancelar = { aArchivar = null }
        ) {
            Text(
                "\"${obligacion.nombre}\" dejará de aparecer en los próximos pagos. " +
                    "Los pagos ya registrados se conservan y podrás reactivarlo desde «Ocultos».",
                style = EstilosTexto.cuerpo
            )
        }
    }
}

@Composable
private fun ResumenObligaciones(totalCentavos: Long) {
    SuperficieVidrio(Modifier.fillMaxWidth()) {
        TextoDetalle("Total fijo al mes")
        MontoAnimado(
            Dinero.formatear(totalCentavos),
            color = LocalTokens.current.textoPrincipal,
            estilo = EstilosTexto.montoFormulario
        )
    }
}

@Composable
private fun visualObligacion() = VisualCategoria(Icons.Outlined.EventRepeat, LocalTokens.current.acento)

@Composable
private fun FilaObligacion(obligacion: Obligacion, onClick: () -> Unit, onArchivar: () -> Unit) {
    FilaLista(
        visual = visualObligacion(),
        titulo = obligacion.nombre,
        modifier = Modifier.clickable(onClickLabel = "Editar", role = Role.Button, onClick = onClick),
        detalle = { TextoDetalle(obligacion.textoFrecuencia()) }
    ) {
        Column(horizontalAlignment = Alignment.End) {
            TextoMonto(Dinero.formatear(obligacion.montoCentavos))
            ChipAccion("Ocultar", onArchivar, destacado = false)
        }
    }
}

@Composable
private fun FilaObligacionInactiva(obligacion: Obligacion, onReactivar: () -> Unit) {
    FilaLista(
        visual = visualObligacion(),
        titulo = obligacion.nombre,
        detalle = { TextoDetalle(obligacion.textoFrecuencia()) }
    ) {
        Column(horizontalAlignment = Alignment.End) {
            TextoMonto(Dinero.formatear(obligacion.montoCentavos))
            ChipAccion("Reactivar", onReactivar)
        }
    }
}
