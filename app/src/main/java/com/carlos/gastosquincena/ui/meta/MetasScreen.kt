package com.carlos.gastosquincena.ui.meta

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.carlos.gastosquincena.data.entity.MetaConSaldo
import com.carlos.gastosquincena.domain.Dinero
import com.carlos.gastosquincena.ui.components.BarraProgreso
import com.carlos.gastosquincena.ui.components.CampoTexto
import com.carlos.gastosquincena.ui.components.ChipAccion
import com.carlos.gastosquincena.ui.components.ChipSeleccion
import com.carlos.gastosquincena.ui.components.DialogoVidrio
import com.carlos.gastosquincena.ui.components.DivisorFila
import com.carlos.gastosquincena.ui.components.EstadoVacio
import com.carlos.gastosquincena.ui.components.EtiquetaCampo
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
fun MetasScreen(
    onNueva: () -> Unit,
    onEditar: (Long) -> Unit,
    vm: MetasViewModel = viewModel(factory = MetasViewModel.Factory)
) {
    val estado by vm.uiState.collectAsStateWithLifecycle()
    var aportarA by remember { mutableStateOf<MetaConSaldo?>(null) }
    var retirarDe by remember { mutableStateOf<MetaConSaldo?>(null) }
    val lista = rememberLazyListState()

    PantallaApp(
        titulo = "Metas",
        conVidrio = lista.estaDesplazada(),
        fab = { FabVidrio(Icons.Outlined.Add, "Agregar meta", onNueva) }
    ) { relleno ->
        LazyColumn(
            state = lista,
            modifier = Modifier.fillMaxSize(),
            contentPadding = rellenoLista(relleno),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (estado.metas.isNotEmpty()) {
                item { ResumenMetas(estado.totalAhorradoCentavos) }
                item {
                    SuperficiePlana(Modifier.fillMaxWidth(), relleno = PaddingValues()) {
                        estado.metas.forEachIndexed { i, meta ->
                            key(meta.meta.id) {
                                if (i > 0) DivisorFila()
                                FilaMeta(
                                    meta,
                                    onEditar = { onEditar(meta.meta.id) },
                                    onAportar = { aportarA = meta },
                                    onRetirar = { retirarDe = meta }
                                )
                            }
                        }
                    }
                }
            } else if (!estado.cargando) {
                item { EstadoVacio(Icons.Outlined.Savings, "Aún no tienes metas de ahorro") }
            }
        }
    }

    aportarA?.let { meta ->
        DialogoAportar(
            meta = meta,
            onConfirmar = { centavos -> vm.aportar(meta.meta, centavos); aportarA = null },
            onCancelar = { aportarA = null }
        )
    }

    retirarDe?.let { meta ->
        DialogoRetirar(
            meta = meta,
            onConfirmar = { centavos, alDisponible, descripcion ->
                vm.retirar(meta.meta, centavos, alDisponible, descripcion)
                retirarDe = null
            },
            onCancelar = { retirarDe = null }
        )
    }
}

@Composable
private fun ResumenMetas(totalCentavos: Long) {
    SuperficieVidrio(Modifier.fillMaxWidth()) {
        TextoDetalle("Total ahorrado")
        MontoAnimado(
            Dinero.formatear(totalCentavos),
            color = LocalTokens.current.textoPrincipal,
            estilo = EstilosTexto.montoFormulario
        )
    }
}

@Composable
private fun FilaMeta(
    item: MetaConSaldo,
    onEditar: () -> Unit,
    onAportar: () -> Unit,
    onRetirar: () -> Unit
) {
    val t = LocalTokens.current
    val meta = item.meta
    val objetivo = meta.objetivoCentavos
    val cumplida = objetivo != null && item.saldoCentavos >= objetivo
    FilaLista(
        visual = visualDeCategoria(null, meta.icono),
        titulo = meta.nombre,
        modifier = Modifier.clickable(onClickLabel = "Editar", role = Role.Button, onClick = onEditar),
        detalle = {
            when {
                objetivo == null -> TextoDetalle("Sin límite")
                cumplida -> TextoDetalle("¡Meta cumplida! · objetivo ${Dinero.formatear(objetivo)}", color = t.ingreso)
                else -> TextoDetalle("Faltan ${Dinero.formatear(objetivo - item.saldoCentavos)} de ${Dinero.formatear(objetivo)}")
            }
            if (objetivo != null) {
                BarraProgreso(
                    fraccion = item.saldoCentavos.toFloat() / objetivo,
                    color = if (cumplida) t.ingreso else t.acento,
                    modifier = Modifier.padding(top = 8.dp),
                    alto = 4.dp
                )
            }
            Row(
                modifier = Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChipAccion("Aportar", onAportar)
                if (item.saldoCentavos > 0) ChipAccion("Retirar", onRetirar, destacado = false)
            }
        }
    ) {
        TextoMonto(Dinero.formatear(item.saldoCentavos), estilo = EstilosTexto.montoFila)
    }
}

@Composable
private fun DialogoAportar(
    meta: MetaConSaldo,
    onConfirmar: (Long) -> Unit,
    onCancelar: () -> Unit
) {
    var monto by rememberSaveable { mutableStateOf("") }
    val centavos = Dinero.aCentavos(monto)
    DialogoVidrio(
        titulo = "Aportar a ${meta.meta.nombre}",
        textoConfirmar = "Aportar",
        onConfirmar = { centavos?.let(onConfirmar) },
        onCancelar = onCancelar,
        confirmarHabilitado = centavos != null
    ) {
        CampoTexto(
            valor = monto,
            onCambio = { monto = it },
            etiqueta = "Monto",
            prefijo = "$",
            teclado = KeyboardType.Decimal,
            ayuda = "Se descuenta del disponible de la quincena actual."
        )
    }
}

/** Pregunta qué pasó con el dinero: si vuelve al disponible o si ya se gastó. */
@Composable
private fun DialogoRetirar(
    meta: MetaConSaldo,
    onConfirmar: (centavos: Long, alDisponible: Boolean, descripcion: String?) -> Unit,
    onCancelar: () -> Unit
) {
    var monto by rememberSaveable { mutableStateOf("") }
    var alDisponible by rememberSaveable { mutableStateOf(true) }
    var descripcion by rememberSaveable { mutableStateOf("") }
    val centavos = Dinero.aCentavos(monto)
    val excede = centavos != null && centavos > meta.saldoCentavos
    DialogoVidrio(
        titulo = "Retirar de ${meta.meta.nombre}",
        textoConfirmar = "Retirar",
        onConfirmar = { centavos?.let { onConfirmar(it, alDisponible, descripcion.ifBlank { null }) } },
        onCancelar = onCancelar,
        confirmarHabilitado = centavos != null && !excede
    ) {
        CampoTexto(
            valor = monto,
            onCambio = { monto = it },
            etiqueta = "Monto",
            prefijo = "$",
            teclado = KeyboardType.Decimal,
            ayuda = if (excede) {
                "La meta solo tiene ${Dinero.formatear(meta.saldoCentavos)}"
            } else {
                "Disponible en la meta: ${Dinero.formatear(meta.saldoCentavos)}"
            }
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            EtiquetaCampo("¿Qué pasó con el dinero?")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChipSeleccion(alDisponible, { alDisponible = true }, "Vuelve al disponible")
                ChipSeleccion(!alDisponible, { alDisponible = false }, "Lo gasté")
            }
        }
        if (alDisponible) {
            Text(
                "Se suma al disponible de la quincena actual.",
                style = EstilosTexto.detalle,
                color = LocalTokens.current.textoSecundario
            )
        } else {
            CampoTexto(
                valor = descripcion,
                onCambio = { descripcion = it },
                etiqueta = "¿En qué lo gastaste? (opcional)",
                placeholder = "Ej. Laptop",
                ayuda = "Queda anotado en Movimientos; el disponible no cambia porque ya se descontó al aportar."
            )
        }
    }
}
