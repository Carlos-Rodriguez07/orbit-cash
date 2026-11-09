package com.carlos.gastosquincena.ui.inicio

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.carlos.gastosquincena.data.entity.Movimiento
import com.carlos.gastosquincena.data.entity.MovimientoConCategoria
import com.carlos.gastosquincena.data.entity.TipoMovimiento
import com.carlos.gastosquincena.domain.Dinero
import com.carlos.gastosquincena.domain.OrigenPago
import com.carlos.gastosquincena.domain.PagoPendiente
import com.carlos.gastosquincena.domain.Quincena
import com.carlos.gastosquincena.domain.ResumenQuincena
import com.carlos.gastosquincena.ui.components.BotonSecundario
import com.carlos.gastosquincena.ui.components.ChipAccion
import com.carlos.gastosquincena.ui.components.DialogoVidrio
import com.carlos.gastosquincena.ui.components.DivisorFila
import com.carlos.gastosquincena.ui.components.EstadoVacio
import com.carlos.gastosquincena.ui.components.FabVidrio
import com.carlos.gastosquincena.ui.components.FilaDeslizable
import com.carlos.gastosquincena.ui.components.FilaLista
import com.carlos.gastosquincena.ui.components.MontoAnimado
import com.carlos.gastosquincena.ui.components.PantallaApp
import com.carlos.gastosquincena.ui.components.RaizApp
import com.carlos.gastosquincena.ui.components.SuperficiePlana
import com.carlos.gastosquincena.ui.components.SuperficieVidrio
import com.carlos.gastosquincena.ui.components.TextoDetalle
import com.carlos.gastosquincena.ui.components.TextoMonto
import com.carlos.gastosquincena.ui.components.estaDesplazada
import com.carlos.gastosquincena.ui.components.rellenoLista
import com.carlos.gastosquincena.ui.components.visualDeCategoria
import com.carlos.gastosquincena.ui.theme.EstilosTexto
import com.carlos.gastosquincena.ui.theme.GastosTheme
import com.carlos.gastosquincena.ui.theme.LocalTokens
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val formatoDia = DateTimeFormatter.ofPattern("EEE d", Locale("es"))
private val formatoDisponible = DateTimeFormatter.ofPattern("d MMM", Locale("es"))

private val SeparacionBloques = 16.dp

@Composable
fun InicioScreen(
    onNuevoMovimiento: () -> Unit,
    onEditarMovimiento: (Long) -> Unit,
    onVerDeudas: () -> Unit,
    onVerObligaciones: () -> Unit,
    vm: InicioViewModel = viewModel(factory = InicioViewModel.Factory)
) {
    val estado by vm.uiState.collectAsStateWithLifecycle()
    var aEliminar by remember { mutableStateOf<MovimientoConCategoria?>(null) }

    ContenidoInicio(
        estado = estado,
        onNuevoMovimiento = onNuevoMovimiento,
        onVerDeudas = onVerDeudas,
        onVerObligaciones = onVerObligaciones,
        onAnterior = vm::quincenaAnterior,
        onSiguiente = vm::quincenaSiguiente,
        onHoy = vm::irAQuincenaActual,
        onPagar = vm::pagar,
        onEliminar = { aEliminar = it },
        onEditar = onEditarMovimiento
    )

    aEliminar?.let { item ->
        DialogoVidrio(
            titulo = "¿Eliminar movimiento?",
            textoConfirmar = "Eliminar",
            onConfirmar = { vm.eliminar(item); aEliminar = null },
            onCancelar = { aEliminar = null }
        ) {
            Text(
                "\"${item.movimiento.descripcion}\" por ${Dinero.formatear(item.movimiento.montoCentavos)}",
                style = EstilosTexto.cuerpo
            )
        }
    }
}

@Composable
private fun ContenidoInicio(
    estado: InicioUiState,
    onNuevoMovimiento: () -> Unit,
    onVerDeudas: () -> Unit,
    onVerObligaciones: () -> Unit,
    onAnterior: () -> Unit,
    onSiguiente: () -> Unit,
    onHoy: () -> Unit,
    onPagar: (PagoPendiente) -> Unit,
    onEliminar: (MovimientoConCategoria) -> Unit,
    onEditar: (Long) -> Unit
) {
    val lista = rememberLazyListState()
    PantallaApp(
        titulo = "Mis gastos",
        conVidrio = lista.estaDesplazada(),
        fab = { FabVidrio(Icons.Outlined.Add, "Agregar movimiento", onNuevoMovimiento) }
    ) { relleno ->
        LazyColumn(
            state = lista,
            modifier = Modifier.fillMaxSize(),
            contentPadding = rellenoLista(relleno),
            verticalArrangement = Arrangement.spacedBy(SeparacionBloques)
        ) {
            item { SelectorQuincena(estado.quincena, onAnterior, onSiguiente, onHoy) }
            item { TarjetaResumen(estado) }
            item { Accesos(onVerDeudas, onVerObligaciones) }
            item { TituloSeccion("Pagos de esta quincena") }
            item { BloquePagos(estado.pagos, onPagar) }
            item { TituloSeccion("Movimientos") }
            item { BloqueMovimientos(estado, onEliminar, onEditar) }
        }
    }
}

@Composable
private fun SelectorQuincena(
    quincena: Quincena,
    onAnterior: () -> Unit,
    onSiguiente: () -> Unit,
    onHoy: () -> Unit
) {
    val t = LocalTokens.current
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onAnterior) {
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                contentDescription = "Quincena anterior",
                tint = t.textoPrincipal
            )
        }
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(quincena.etiqueta(), style = EstilosTexto.cuerpo, color = t.textoPrincipal)
            TextoDetalle(quincena.rango())
            if (quincena != Quincena.actual()) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(percent = 50))
                        .clickable(role = Role.Button, onClick = onHoy)
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Ir a la actual", style = EstilosTexto.detalle, color = t.acento)
                }
            }
        }
        IconButton(onClick = onSiguiente) {
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = "Quincena siguiente",
                tint = t.textoPrincipal
            )
        }
    }
}

@Composable
private fun TarjetaResumen(estado: InicioUiState) {
    val t = LocalTokens.current
    SuperficieVidrio(Modifier.fillMaxWidth()) {
        TextoDetalle("Disponible después de pagos")
        MontoAnimado(
            Dinero.formatear(estado.disponibleCentavos),
            color = if (estado.disponibleCentavos < 0) t.gasto else t.textoPrincipal,
            estilo = EstilosTexto.montoHero
        )
        Spacer(Modifier.height(12.dp))
        BarraProgreso(estado.fraccionGastada)
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ColumnaDato("Ingresos", estado.resumen.ingresosCentavos, t.ingreso, Modifier.weight(1f))
            ColumnaDato("Gastos", estado.resumen.gastosCentavos, t.gasto, Modifier.weight(1f))
            ColumnaDato("Pendiente", estado.pendienteCentavos, t.pendiente, Modifier.weight(1f))
        }
    }
}

/** Porción gastada del ingreso; pasa a color de gasto cuando se supera el 100 %. */
@Composable
private fun BarraProgreso(fraccion: Float) {
    val t = LocalTokens.current
    val forma = CircleShape
    val visible = fraccion.coerceIn(0f, 1f)
    Box(
        Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(forma)
            .background(t.divisor)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(visible, 0f..1f) }
    ) {
        Box(
            Modifier
                .fillMaxWidth(visible)
                .fillMaxHeight()
                .clip(forma)
                .background(if (fraccion > 1f) t.gasto else t.acento)
        )
    }
}

@Composable
private fun ColumnaDato(etiqueta: String, centavos: Long, color: Color, modifier: Modifier) {
    Column(modifier) {
        TextoDetalle(etiqueta)
        // Se encoge para que los montos grandes quepan en una columna angosta.
        BasicText(
            text = Dinero.formatear(centavos),
            style = EstilosTexto.montoLista.copy(color = color),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 15.sp)
        )
    }
}

@Composable
private fun Accesos(onVerDeudas: () -> Unit, onVerObligaciones: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BotonSecundario(
            "Deudas",
            onVerDeudas,
            modifier = Modifier.weight(1f).fillMaxHeight(),
            icono = Icons.Outlined.CreditCard
        )
        BotonSecundario(
            "Obligaciones fijas",
            onVerObligaciones,
            modifier = Modifier.weight(1f).fillMaxHeight(),
            icono = Icons.Outlined.EventRepeat
        )
    }
}

@Composable
private fun TituloSeccion(texto: String) {
    Text(texto, style = EstilosTexto.tituloSeccion, color = LocalTokens.current.textoSecundario)
}

@Composable
private fun BloquePagos(pagos: List<PagoPendiente>, onPagar: (PagoPendiente) -> Unit) {
    if (pagos.isEmpty()) {
        EstadoVacio(Icons.Outlined.EventAvailable, "Nada por pagar en esta quincena")
        return
    }
    SuperficiePlana(Modifier.fillMaxWidth(), relleno = PaddingValues()) {
        pagos.forEachIndexed { i, pago ->
            key(pago.origen, pago.refId) {
                if (i > 0) DivisorFila()
                FilaPago(pago, onPagar = { onPagar(pago) })
            }
        }
    }
}

@Composable
private fun FilaPago(pago: PagoPendiente, onPagar: () -> Unit) {
    val t = LocalTokens.current
    val hoy = LocalDate.now()
    val vencido = !pago.pagado && pago.vence.isBefore(hoy)
    val tipo = if (pago.origen == OrigenPago.DEUDA) "Deuda" else "Fijo"
    FilaLista(
        visual = visualDeCategoria(pago.categoriaNombre, pago.categoriaIcono),
        titulo = pago.nombre,
        detalle = {
            TextoDetalle("$tipo · vence ${pago.vence.format(formatoDia)}")
            if (vencido) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).background(t.pendiente, CircleShape))
                    Spacer(Modifier.width(6.dp))
                    TextoDetalle("Vencido", color = t.pendiente)
                }
            }
        }
    ) {
        Column(horizontalAlignment = Alignment.End) {
            TextoMonto("-" + Dinero.formatear(pago.montoCentavos), color = t.gasto)
            if (pago.pagado) {
                Row(
                    modifier = Modifier.heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Outlined.Check,
                        contentDescription = null,
                        tint = t.ingreso,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    TextoDetalle("Pagado", color = t.ingreso)
                }
            } else if (pago.sePuedePagar(hoy)) {
                ChipAccion("Pagar", onPagar)
            } else {
                Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                    TextoDetalle("Disponible el ${pago.disponibleDesde.format(formatoDisponible).replace(".", "")}")
                }
            }
        }
    }
}

@Composable
private fun BloqueMovimientos(
    estado: InicioUiState,
    onEliminar: (MovimientoConCategoria) -> Unit,
    onEditar: (Long) -> Unit
) {
    if (estado.movimientos.isEmpty()) {
        if (!estado.cargando) EstadoVacio(Icons.AutoMirrored.Outlined.ReceiptLong, "Aún no hay movimientos")
        return
    }
    SuperficiePlana(Modifier.fillMaxWidth(), relleno = PaddingValues()) {
        estado.movimientos.forEachIndexed { i, item ->
            key(item.movimiento.id) {
                if (i > 0) DivisorFila()
                FilaDeslizable("Eliminar ${item.movimiento.descripcion}", onEliminar = { onEliminar(item) }) {
                    FilaMovimiento(item, onEditar = { onEditar(item.movimiento.id) })
                }
            }
        }
    }
}

@Composable
private fun FilaMovimiento(item: MovimientoConCategoria, onEditar: () -> Unit) {
    val t = LocalTokens.current
    val m = item.movimiento
    val esIngreso = m.tipo == TipoMovimiento.INGRESO
    val fecha = LocalDate.ofEpochDay(m.fecha).format(formatoDia)
    // Un pago enlazado no se edita: cambiarlo descuadraría el saldo de la deuda o su estado de pagado.
    val editable = m.deudaId == null && m.obligacionId == null
    FilaLista(
        visual = visualDeCategoria(item.categoriaNombre, item.categoriaIcono),
        titulo = m.descripcion,
        modifier = if (editable) {
            Modifier.clickable(onClickLabel = "Editar", role = Role.Button, onClick = onEditar)
        } else {
            Modifier
        },
        detalle = { TextoDetalle("${item.categoriaNombre ?: "Sin categoría"} · $fecha") }
    ) {
        TextoMonto(
            (if (esIngreso) "+" else "-") + Dinero.formatear(m.montoCentavos),
            color = if (esIngreso) t.ingreso else t.gasto
        )
    }
}

// ---------- Previews ----------

private val estadoEjemplo = InicioUiState(
    resumen = ResumenQuincena(ingresosCentavos = 75_000, gastosCentavos = 32_450),
    pagos = listOf(
        PagoPendiente(OrigenPago.DEUDA, 1, "Tarjeta BAC", 12_000, LocalDate.now().minusDays(1), false, "Deudas"),
        PagoPendiente(OrigenPago.OBLIGACION, 2, "Internet", 3_500, LocalDate.now(), true, "Servicios")
    ),
    movimientos = listOf(
        MovimientoConCategoria(
            Movimiento(1, TipoMovimiento.GASTO, 4_520, "Supermercado", LocalDate.now().toEpochDay(), null),
            "Comida"
        ),
        MovimientoConCategoria(
            Movimiento(2, TipoMovimiento.INGRESO, 75_000, "Quincena", LocalDate.now().toEpochDay(), null),
            "Salario"
        )
    ),
    cargando = false
)

@PreviewLightDark
@Composable
private fun PreviewInicio() {
    GastosTheme {
        RaizApp {
            ContenidoInicio(estadoEjemplo, {}, {}, {}, {}, {}, {}, {}, {}, {})
        }
    }
}
