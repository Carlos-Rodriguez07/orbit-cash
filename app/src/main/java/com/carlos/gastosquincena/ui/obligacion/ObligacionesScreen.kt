package com.carlos.gastosquincena.ui.obligacion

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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.carlos.gastosquincena.data.entity.Frecuencia
import com.carlos.gastosquincena.data.entity.Obligacion
import com.carlos.gastosquincena.domain.Dinero
import com.carlos.gastosquincena.ui.components.ChipAccion
import com.carlos.gastosquincena.ui.components.DialogoVidrio
import com.carlos.gastosquincena.ui.components.DivisorFila
import com.carlos.gastosquincena.ui.components.EstadoVacio
import com.carlos.gastosquincena.ui.components.FabVidrio
import com.carlos.gastosquincena.ui.components.FilaLista
import com.carlos.gastosquincena.ui.components.MontoAnimado
import com.carlos.gastosquincena.ui.components.PantallaApp
import com.carlos.gastosquincena.ui.components.SuperficiePlana
import com.carlos.gastosquincena.ui.components.SuperficieVidrio
import com.carlos.gastosquincena.ui.components.TextoDetalle
import com.carlos.gastosquincena.ui.components.TextoMonto
import com.carlos.gastosquincena.ui.components.VisualCategoria
import com.carlos.gastosquincena.ui.components.estaDesplazada
import com.carlos.gastosquincena.ui.components.rellenoLista
import com.carlos.gastosquincena.ui.theme.EstilosTexto
import com.carlos.gastosquincena.ui.theme.LocalTokens

/** Una obligación quincenal se paga dos veces al mes. */
private fun Obligacion.centavosAlMes(): Long = when (frecuencia) {
    Frecuencia.MENSUAL -> montoCentavos
    Frecuencia.QUINCENAL -> montoCentavos * 2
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
    val lista = rememberLazyListState()

    PantallaApp(
        titulo = "Obligaciones fijas",
        onVolver = onVolver,
        conVidrio = lista.estaDesplazada(),
        fab = { FabVidrio(Icons.Outlined.Add, "Agregar obligación", onNueva) }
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
                item { EstadoVacio(Icons.Outlined.EventRepeat, "No tienes obligaciones fijas") }
            }
        }
    }

    aArchivar?.let { obligacion ->
        DialogoVidrio(
            titulo = "¿Archivar obligación?",
            textoConfirmar = "Archivar",
            onConfirmar = { vm.archivar(obligacion); aArchivar = null },
            onCancelar = { aArchivar = null }
        ) {
            Text(
                "\"${obligacion.nombre}\" dejará de aparecer en los pagos de la quincena. " +
                    "Los pagos ya registrados se conservan.",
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
private fun FilaObligacion(obligacion: Obligacion, onClick: () -> Unit, onArchivar: () -> Unit) {
    val t = LocalTokens.current
    val detalle = when (obligacion.frecuencia) {
        Frecuencia.MENSUAL -> "Mensual · día ${obligacion.diaVencimiento}"
        Frecuencia.QUINCENAL ->
            "Quincenal · días ${obligacion.diaVencimiento} y ${obligacion.diaVencimiento + 15}"
    }
    FilaLista(
        visual = VisualCategoria(Icons.Outlined.EventRepeat, t.acento),
        titulo = obligacion.nombre,
        modifier = Modifier.clickable(onClickLabel = "Editar", role = Role.Button, onClick = onClick),
        detalle = { TextoDetalle(detalle) }
    ) {
        Column(horizontalAlignment = Alignment.End) {
            TextoMonto(Dinero.formatear(obligacion.montoCentavos))
            ChipAccion("Archivar", onArchivar, destacado = false)
        }
    }
}
