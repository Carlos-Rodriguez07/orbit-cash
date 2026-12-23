package kinox.orbitcash.ui.obligacion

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kinox.orbitcash.data.entity.Frecuencia
import kinox.orbitcash.data.entity.Obligacion
import kinox.orbitcash.domain.Dinero
import kinox.orbitcash.ui.components.BloquePlegable
import kinox.orbitcash.ui.components.BotonPrincipal
import kinox.orbitcash.ui.components.BotonTexto
import kinox.orbitcash.ui.components.DivisorFila
import kinox.orbitcash.ui.components.EstadoVacio
import kinox.orbitcash.ui.components.FilaEnlace
import kinox.orbitcash.ui.components.FilaLista
import kinox.orbitcash.ui.components.MontoGrande
import kinox.orbitcash.ui.components.PantallaApp
import kinox.orbitcash.ui.components.SuperficiePlana
import kinox.orbitcash.ui.components.TextoDetalle
import kinox.orbitcash.ui.components.TextoMonto
import kinox.orbitcash.ui.components.VisualCategoria
import kinox.orbitcash.ui.components.estaDesplazada
import kinox.orbitcash.ui.components.rellenoLista
import kinox.orbitcash.ui.components.visualDeCategoria
import kinox.orbitcash.ui.theme.EstilosTexto

/** Una obligación quincenal se paga dos veces al mes. */
private fun Obligacion.vecesAlMes(): Int = if (frecuencia == Frecuencia.QUINCENAL) 2 else 1

private fun Obligacion.centavosAlMes(): Long = montoCentavos * vecesAlMes()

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
    var inactivasVisibles by rememberSaveable { mutableStateOf(false) }
    val lista = rememberLazyListState()

    PantallaApp(
        titulo = "Pagos fijos",
        onVolver = onVolver,
        conVidrio = lista.estaDesplazada(),
        // Sin pagos fijos el botón va en medio, junto a la explicación.
        pie = if (estado.obligaciones.isEmpty()) null else {
            { BotonPrincipal("Agregar pago fijo", onNueva, Modifier.fillMaxWidth(), icono = Icons.Outlined.Add) }
        }
    ) { relleno ->
        LazyColumn(
            state = lista,
            modifier = Modifier.fillMaxSize(),
            contentPadding = rellenoLista(relleno),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (estado.obligaciones.isNotEmpty()) {
                item(key = "monto") {
                    val veces = estado.obligaciones.sumOf { it.vecesAlMes() }
                    MontoGrande(
                        "Total fijo al mes",
                        estado.obligaciones.sumOf { it.centavosAlMes() },
                        if (veces == 1) "1 pago cada mes" else "$veces pagos cada mes"
                    )
                }
                item(key = "pagos") {
                    SuperficiePlana(Modifier.fillMaxWidth(), relleno = PaddingValues()) {
                        estado.obligaciones.forEachIndexed { i, obligacion ->
                            key(obligacion.id) {
                                if (i > 0) DivisorFila()
                                FilaObligacion(obligacion, estado.visual(obligacion), onClick = { onEditar(obligacion.id) })
                            }
                        }
                    }
                }
            } else if (!estado.cargando) {
                item(key = "vacio") {
                    EstadoVacio(
                        Icons.Outlined.EventRepeat,
                        "No tienes pagos fijos",
                        "Agrega lo que pagas siempre y OrbitCash lo aparta de lo que te queda.",
                        accion = "Agregar pago fijo",
                        onAccion = onNueva,
                        modifier = if (estado.inactivas.isEmpty()) Modifier.fillParentMaxHeight(0.8f) else Modifier
                    )
                }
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
                                FilaObligacionInactiva(obligacion, estado.visual(obligacion), onReactivar = { vm.reactivar(obligacion) })
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun ObligacionesUiState.visual(obligacion: Obligacion): VisualCategoria =
    categorias[obligacion.categoriaId]?.let { visualDeCategoria(it.nombre, it.icono) }
        ?: VisualCategoria(Icons.Outlined.EventRepeat)

@Composable
private fun FilaObligacion(obligacion: Obligacion, visual: VisualCategoria, onClick: () -> Unit) {
    FilaEnlace(visual, obligacion.nombre, obligacion.textoFrecuencia(), onClick, etiquetaClic = "Editar") {
        TextoMonto(Dinero.formatear(obligacion.montoCentavos), estilo = EstilosTexto.montoFila.copy(fontSize = 18.sp))
    }
}

@Composable
private fun FilaObligacionInactiva(obligacion: Obligacion, visual: VisualCategoria, onReactivar: () -> Unit) {
    FilaLista(visual, obligacion.nombre, detalle = { TextoDetalle(obligacion.textoFrecuencia()) }) {
        Column(horizontalAlignment = Alignment.End) {
            TextoMonto(Dinero.formatear(obligacion.montoCentavos))
            BotonTexto("Reactivar", onReactivar)
        }
    }
}
