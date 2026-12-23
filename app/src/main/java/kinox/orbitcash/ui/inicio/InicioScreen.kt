package kinox.orbitcash.ui.inicio

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import kinox.orbitcash.data.entity.Movimiento
import kinox.orbitcash.data.entity.MovimientoConCategoria
import kinox.orbitcash.data.entity.TipoMovimiento
import kinox.orbitcash.domain.DiaDeActividad
import kinox.orbitcash.domain.Dinero
import kinox.orbitcash.domain.OrigenPago
import kinox.orbitcash.domain.PagoPendiente
import kinox.orbitcash.domain.Pista
import kinox.orbitcash.domain.ResumenPeriodo
import kinox.orbitcash.domain.TipoPeriodo
import kinox.orbitcash.domain.porDia
import kinox.orbitcash.domain.tituloDelDia
import kinox.orbitcash.ui.components.AvisoDeshacer
import kinox.orbitcash.ui.components.BotonPrincipal
import kinox.orbitcash.ui.components.BotonTexto
import kinox.orbitcash.ui.components.DialogoApp
import kinox.orbitcash.ui.components.DivisorFila
import kinox.orbitcash.ui.components.FilaDeslizable
import kinox.orbitcash.ui.components.FilaEnlace
import kinox.orbitcash.ui.components.FilaLista
import kinox.orbitcash.ui.components.PantallaApp
import kinox.orbitcash.ui.components.RaizApp
import kinox.orbitcash.ui.components.SelectorFechas
import kinox.orbitcash.ui.components.SuperficiePlana
import kinox.orbitcash.ui.components.TextoDetalle
import kinox.orbitcash.ui.components.TextoDialogo
import kinox.orbitcash.ui.components.TextoMonto
import kinox.orbitcash.ui.components.VisualCategoria
import kinox.orbitcash.ui.components.estaDesplazada
import kinox.orbitcash.ui.components.rellenoLista
import kinox.orbitcash.ui.components.visualDeCategoria
import kinox.orbitcash.ui.theme.EstilosTexto
import kinox.orbitcash.ui.theme.GastosTheme
import kinox.orbitcash.ui.theme.LocalTokens

private val SeparacionBloques = 16.dp

private const val MILIS_PARA_DESHACER = 6_000L

@Composable
fun InicioScreen(
    onEditarMovimiento: (Long) -> Unit,
    onAbrirMas: () -> Unit,
    acciones: AccionesInicio,
    /** Lo pidió el formulario de edición; se borra aquí porque aquí sale "Deshacer". */
    movimientoAEliminar: Long?,
    onEliminacionAtendida: () -> Unit,
    vm: InicioViewModel = viewModel(factory = InicioViewModel.Factory)
) {
    val estado by vm.uiState.collectAsStateWithLifecycle()
    val pista by vm.pista.collectAsStateWithLifecycle()
    val aviso by vm.aviso.collectAsStateWithLifecycle()
    val borrado by vm.borrado.collectAsStateWithLifecycle()
    // Con TalkBack u otras ayudas, el sistema puede pedir más tiempo para alcanzar el botón.
    val milisParaDeshacer = LocalAccessibilityManager.current?.calculateRecommendedTimeoutMillis(
        MILIS_PARA_DESHACER, containsText = true, containsControls = true
    ) ?: MILIS_PARA_DESHACER
    LaunchedEffect(movimientoAEliminar) {
        if (movimientoAEliminar != null) {
            vm.eliminar(movimientoAEliminar, milisParaDeshacer)
            onEliminacionAtendida()
        }
    }
    var aQuitar by remember { mutableStateOf<PagoPendiente?>(null) }

    ContenidoInicio(
        estado = estado,
        onAnterior = vm::periodoAnterior,
        onSiguiente = vm::periodoSiguiente,
        onHoy = vm::irAlPeriodoActual,
        onIniciarHoy = vm::iniciarHoy,
        onDeshacerAdelanto = vm::deshacerAdelanto,
        onPagar = vm::pagar,
        onQuitarPago = { aQuitar = it },
        onEliminar = { vm.eliminar(it.movimiento, milisParaDeshacer) },
        onEditar = onEditarMovimiento,
        onAbrirMas = onAbrirMas,
        acciones = acciones,
        onAlternarCifras = vm::alternarCifras,
        pista = pista,
        onCerrarPista = vm::cerrarPista,
        avisoInferior = {
            AvisoDeshacer(
                mensaje = borrado?.let {
                    when {
                        it.deudaId != null -> "Pago eliminado. El saldo de la deuda subió."
                        it.tipo == TipoMovimiento.INGRESO -> "Ingreso eliminado"
                        else -> "Gasto eliminado"
                    }
                },
                onDeshacer = vm::deshacerBorrado
            )
        }
    )

    aQuitar?.let { pago ->
        DialogoApp(
            titulo = "¿Quitar pago?",
            textoConfirmar = "Quitar pago",
            onConfirmar = { vm.quitarPago(pago); aQuitar = null },
            onCancelar = { aQuitar = null }
        ) {
            TextoDialogo(
                "Se elimina el gasto de ${Dinero.formatear(pago.montoCentavos)} de \"${pago.nombre}\" " +
                    if (pago.origen == OrigenPago.DEUDA) {
                        "y el saldo de la deuda vuelve a subir."
                    } else {
                        "y vuelve a quedar pendiente."
                    }
            )
        }
    }

    aviso?.let {
        DialogoApp(
            titulo = it.titulo,
            textoConfirmar = "Entendido",
            onConfirmar = vm::cerrarAviso,
            onCancelar = null
        ) {
            TextoDialogo(it.mensaje)
        }
    }
}

@Composable
private fun ContenidoInicio(
    estado: InicioUiState,
    onAnterior: () -> Unit,
    onSiguiente: () -> Unit,
    onHoy: () -> Unit,
    onIniciarHoy: () -> Unit,
    onDeshacerAdelanto: () -> Unit,
    onPagar: (PagoPendiente) -> Unit,
    onQuitarPago: (PagoPendiente) -> Unit,
    onEliminar: (MovimientoConCategoria) -> Unit,
    onEditar: (Long) -> Unit,
    onAbrirMas: () -> Unit,
    acciones: AccionesInicio,
    onAlternarCifras: () -> Unit = {},
    pista: Pista? = null,
    onCerrarPista: (Pista) -> Unit = {},
    avisoInferior: @Composable () -> Unit = {}
) {
    val lista = rememberLazyListState()
    val dias = remember(estado.movimientos) { estado.movimientos.porDia() }
    PantallaApp(
        titulo = "Mis gastos",
        conVidrio = lista.estaDesplazada(),
        enLugarDelTitulo = {
            SelectorFechas(
                estado.periodo.etiqueta(),
                estado.rango,
                estado.periodo.tipo.nombre.replaceFirstChar { it.uppercase() },
                onAnterior,
                onSiguiente
            )
        },
        accion = {
            IconButton(onClick = onAbrirMas) {
                Icon(
                    Icons.Outlined.Settings,
                    contentDescription = "Más",
                    tint = LocalTokens.current.textoPrincipal
                )
            }
        },
        avisoInferior = avisoInferior
    ) { relleno ->
        LazyColumn(
            state = lista,
            modifier = Modifier.fillMaxSize(),
            contentPadding = rellenoLista(relleno),
            verticalArrangement = Arrangement.spacedBy(SeparacionBloques)
        ) {
            item(key = "monto") { MontoPrincipal(estado, onAlternarCifras) }
            item(key = "acciones") { FilaAcciones(acciones) }
            if (estado.estaVacio && estado.esActual) {
                item(key = "empezar") { PrimerosPasos(estado, acciones) }
            } else if (!estado.cargando) {
                item(key = "pagos") { SeccionPagos(estado, onPagar, onQuitarPago) }
            }
            if (estado.puedeIniciarHoy || estado.adelantoManual || !estado.esActual) {
                item(key = "periodo") { AccionesPeriodo(estado, onHoy, onIniciarHoy, onDeshacerAdelanto) }
            }
            pista?.let { item(key = "pista") { TarjetaPista(it, onCerrar = { onCerrarPista(it) }) } }
            if (dias.isEmpty() && estado.pagos.isNotEmpty() && estado.esActual) {
                item(key = "sin actividad") {
                    TextoDetalle("Aún no hay movimientos. Toca Registrar para anotar un gasto o un ingreso.")
                }
            }
            items(dias, key = { it.fecha.toEpochDay() }) { dia -> BloqueDia(dia, onEliminar, onEditar) }
        }
    }
}

/** Lo primero que hay que anotar para que el monto de arriba diga algo. */
@Composable
private fun PrimerosPasos(estado: InicioUiState, acciones: AccionesInicio) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Para empezar", style = EstilosTexto.tituloSeccion, color = LocalTokens.current.textoPrincipal)
        SuperficiePlana(Modifier.fillMaxWidth(), relleno = PaddingValues()) {
            FilaEnlace(
                VisualCategoria(Icons.Outlined.Payments), "Anota tu ingreso",
                "Lo que recibes ${estado.periodo.tipo.este}", acciones.registrarIngreso
            )
            DivisorFila()
            FilaEnlace(
                VisualCategoria(Icons.Outlined.EventRepeat), "Agrega tus pagos fijos",
                "Luz, internet, alquiler…", acciones.nuevoPagoFijo
            )
            DivisorFila()
            FilaEnlace(
                VisualCategoria(Icons.AutoMirrored.Outlined.ReceiptLong), "Registra tu primer gasto",
                "Aparecerá aquí, ordenado por día", acciones.registrar
            )
        }
    }
}

@Composable
private fun SeccionPagos(
    estado: InicioUiState,
    onPagar: (PagoPendiente) -> Unit,
    onQuitarPago: (PagoPendiente) -> Unit
) {
    val t = LocalTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Próximos pagos",
                style = EstilosTexto.tituloSeccion,
                color = t.textoPrincipal,
                modifier = Modifier.weight(1f)
            )
            // Las tarjetas que no caben quedan fuera de la vista: el número avisa que hay más.
            val porPagar = estado.pagos.count { !it.pagado }
            if (porPagar > 0) TextoDetalle("$porPagar por pagar · ${Dinero.formatear(estado.pendienteCentavos)}")
        }
        if (estado.pagos.isEmpty()) {
            TextoDetalle("Nada por pagar en ${estado.periodo.tipo.este}.")
        } else {
            TarjetasDePago(estado.pagos, onPagar, onQuitarPago)
        }
    }
}

/** Solo aparece cuando hay algo que decidir sobre el periodo. */
@Composable
private fun AccionesPeriodo(
    estado: InicioUiState,
    onHoy: () -> Unit,
    onIniciarHoy: () -> Unit,
    onDeshacerAdelanto: () -> Unit
) {
    val t = LocalTokens.current
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (estado.puedeIniciarHoy) {
            // Cuando el pago llega antes (feriado, Semana Santa, adelanto de la empresa).
            SuperficiePlana(Modifier.fillMaxWidth()) {
                Text("¿Ya te pagaron?", style = EstilosTexto.tituloSeccion, color = t.textoPrincipal)
                TextoDetalle("Empieza ${estado.periodo.tipo.este} hoy, sin esperar a la fecha.")
                BotonPrincipal(
                    "Iniciar ${estado.periodo.tipo.este} hoy", onIniciarHoy,
                    Modifier.padding(top = 10.dp).fillMaxWidth(), compacto = true
                )
            }
        }
        if (estado.adelantoManual) BotonTexto("Deshacer inicio adelantado", onDeshacerAdelanto)
        if (!estado.esActual) BotonTexto("Ir ${if (estado.periodo.tipo is TipoPeriodo.Mensual) "al" else "a la"} actual", onHoy)
    }
}

@Composable
private fun TarjetaPista(pista: Pista, onCerrar: () -> Unit) {
    val t = LocalTokens.current
    SuperficiePlana(Modifier.fillMaxWidth(), relleno = PaddingValues(start = 20.dp, end = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Lightbulb, contentDescription = null, tint = t.acento, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Box(Modifier.weight(1f).padding(vertical = 12.dp)) { TextoDetalle(pista.texto, color = t.textoPrincipal) }
            BotonTexto("Entendido", onCerrar)
        }
    }
}

@Composable
private fun BloqueDia(
    dia: DiaDeActividad,
    onEliminar: (MovimientoConCategoria) -> Unit,
    onEditar: (Long) -> Unit
) {
    SuperficiePlana(Modifier.fillMaxWidth(), relleno = PaddingValues(bottom = 6.dp)) {
        Text(
            tituloDelDia(dia.fecha, LocalDate.now()),
            style = EstilosTexto.tituloSeccion,
            color = LocalTokens.current.textoPrincipal,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp)
        )
        dia.movimientos.forEach { item ->
            key(item.movimiento.id) {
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
    // Un pago o un movimiento de meta no se edita: cambiarlo descuadraría el saldo de la deuda o
    // de la meta, o su estado de pagado.
    val editable = m.deudaId == null && m.obligacionId == null && m.metaId == null
    val origen = when {
        item.metaNombre == null -> item.categoriaNombre ?: "Sin categoría"
        m.tipo == TipoMovimiento.GASTO -> "Ahorro · ${item.metaNombre}"
        m.tipo == TipoMovimiento.INGRESO -> "Retiro · ${item.metaNombre}"
        else -> "Gastado de ${item.metaNombre}"
    }
    FilaLista(
        visual = if (item.metaIcono != null) {
            visualDeCategoria(null, item.metaIcono)
        } else {
            visualDeCategoria(item.categoriaNombre, item.categoriaIcono)
        },
        titulo = m.descripcion,
        modifier = if (editable) {
            Modifier.clickable(onClickLabel = "Editar", role = Role.Button, onClick = onEditar)
        } else {
            Modifier
        },
        // Un gasto sin descripción lleva el nombre de su categoría: no hace falta repetirlo.
        detalle = { if (origen != m.descripcion) TextoDetalle(origen) }
    ) {
        // Lo gastado desde una meta ya se descontó al aportarlo: se muestra más claro.
        TextoMonto(
            (if (esIngreso) "+" else "-") + Dinero.formatear(m.montoCentavos),
            color = if (m.tipo == TipoMovimiento.GASTO_META) t.textoSecundario else t.textoPrincipal
        )
    }
}

// ---------- Previews ----------

private val estadoEjemplo = InicioUiState(
    rango = "13–30 nov",
    resumen = ResumenPeriodo(ingresosCentavos = 75_000, gastosCentavos = 32_450),
    pagos = listOf(
        PagoPendiente(
            OrigenPago.DEUDA, 1, "Tarjeta BAC", 12_000, LocalDate.now().minusDays(1), false,
            inicioPeriodo = LocalDate.now().minusDays(5), finPeriodo = LocalDate.now().plusDays(5),
            categoriaNombre = "Deudas"
        ),
        PagoPendiente(
            OrigenPago.OBLIGACION, 2, "Internet", 3_500, LocalDate.now(), true,
            inicioPeriodo = LocalDate.now().minusDays(5), finPeriodo = LocalDate.now().plusDays(5),
            categoriaNombre = "Servicios"
        )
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
            ContenidoInicio(estadoEjemplo, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, AccionesInicio())
        }
    }
}
