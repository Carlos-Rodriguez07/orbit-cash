package com.carlos.gastosquincena.ui.deuda

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.Icon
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
import com.carlos.gastosquincena.data.AppDatabase
import com.carlos.gastosquincena.data.entity.Deuda
import com.carlos.gastosquincena.domain.Dinero
import com.carlos.gastosquincena.ui.components.CampoTexto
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
import com.carlos.gastosquincena.ui.components.estaDesplazada
import com.carlos.gastosquincena.ui.components.rellenoLista
import com.carlos.gastosquincena.ui.components.visualDeCategoria
import com.carlos.gastosquincena.ui.theme.EstilosTexto
import com.carlos.gastosquincena.ui.theme.LocalTokens

@Composable
fun DeudasScreen(
    onVolver: (() -> Unit)? = null,
    onNueva: () -> Unit,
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
        conVidrio = lista.estaDesplazada(),
        fab = { FabVidrio(Icons.Outlined.Add, "Agregar deuda", onNueva) }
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
            titulo = "¿Archivar deuda?",
            textoConfirmar = "Archivar",
            onConfirmar = { vm.archivar(deuda); aArchivar = null },
            onCancelar = { aArchivar = null }
        ) {
            Text(
                "\"${deuda.nombre}\" dejará de aparecer en los pagos de la quincena. " +
                    "Sus pagos se conservan y podrás reactivarla desde «Saldadas / archivadas».",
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
            ChipAccion("Archivar", onArchivar, destacado = false)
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
    val t = LocalTokens.current
    SuperficiePlana(Modifier.fillMaxWidth(), relleno = PaddingValues()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onAlternar)
                .heightIn(min = 56.dp)
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Saldadas / archivadas (${deudas.size})",
                style = EstilosTexto.cuerpo,
                color = t.textoPrincipal,
                modifier = Modifier.weight(1f)
            )
            Icon(
                if (visibles) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                contentDescription = if (visibles) "Ocultar" else "Mostrar",
                tint = t.textoSecundario
            )
        }
        if (visibles) {
            deudas.forEach { deuda ->
                key(deuda.id) {
                    DivisorFila()
                    FilaDeudaInactiva(deuda, onReactivar = { onReactivar(deuda) })
                }
            }
        }
    }
}

@Composable
private fun FilaDeudaInactiva(deuda: Deuda, onReactivar: () -> Unit) {
    FilaLista(
        visual = visualDeCategoria(AppDatabase.CATEGORIA_DEUDAS),
        titulo = deuda.nombre,
        detalle = { TextoDetalle(if (deuda.saldoCentavos > 0) "Archivada" else "Saldada") }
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
