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
import kinox.orbitcash.domain.Guia
import kinox.orbitcash.domain.ObjetivoGuia
import kinox.orbitcash.domain.Pista
import kinox.orbitcash.domain.porDia
import kinox.orbitcash.domain.tituloDelDia
import kinox.orbitcash.ui.components.AvisoDeshacer
import kinox.orbitcash.ui.components.BotonTexto
import kinox.orbitcash.ui.components.DialogoApp
import kinox.orbitcash.ui.components.DivisorFila
import kinox.orbitcash.ui.components.FilaDeslizable
import kinox.orbitcash.ui.components.FilaEnlace
import kinox.orbitcash.ui.components.FilaLista
import kinox.orbitcash.ui.components.PantallaApp
import kinox.orbitcash.ui.components.RaizApp
import kinox.orbitcash.ui.components.SuperficiePlana
import kinox.orbitcash.ui.components.TextoDetalle
import kinox.orbitcash.ui.components.TextoDialogo
import kinox.orbitcash.ui.components.TextoMonto
import kinox.orbitcash.ui.components.VisualCategoria
import kinox.orbitcash.ui.components.estaDesplazada
import kinox.orbitcash.ui.components.rellenoLista
import kinox.orbitcash.ui.components.visualDeCategoria
import kinox.orbitcash.ui.guia.objetivoGuia
import kinox.orbitcash.ui.guia.subirParaLaGuia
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
    val sinDinero by vm.sinDinero.collectAsStateWithLifecycle()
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
                        it.deudaId != null -> "Pago eliminado. La cuota vuelve a estar pendiente."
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
                "Se elimina el gasto de ${Dinero.formatear(pago.montoCentavos)} de \"${pago.nombre}\". " +
                    "El dinero vuelve a tu saldo y el pago queda pendiente."
            )
        }
    }

    sinDinero?.let { pago ->
        DialogoApp(
            titulo = "No te alcanza",
            textoConfirmar = "Pagar igual",
            onConfirmar = { vm.pagarDeTodasFormas(pago) },
            onCancelar = vm::olvidarPago
        ) {
            TextoDialogo(
                "Tienes ${Dinero.formatear(estado.dineroCentavos)} y \"${pago.nombre}\" es de " +
                    "${Dinero.formatear(pago.montoCentavos)}. Si ya lo pagaste con otro dinero, puedes anotarlo igual."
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
    lista.subirParaLaGuia(Guia.INICIO)
    val dias = remember(estado.movimientos) { estado.movimientos.porDia() }
    PantallaApp(
        titulo = "Mis gastos",
        conVidrio = lista.estaDesplazada(),
        accion = {
            IconButton(onClick = onAbrirMas, modifier = Modifier.objetivoGuia(ObjetivoGuia.INICIO_MAS)) {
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
            item(key = "monto") {
                Box(Modifier.objetivoGuia(ObjetivoGuia.INICIO_MONTO)) { MontoPrincipal(estado, onAlternarCifras) }
            }
            item(key = "acciones") {
                Box(Modifier.objetivoGuia(ObjetivoGuia.INICIO_ACCIONES)) { FilaAcciones(acciones) }
            }
            if (estado.estaVacio) {
                item(key = "empezar") {
                    Box(Modifier.objetivoGuia(ObjetivoGuia.INICIO_PRIMEROS_PASOS)) { PrimerosPasos(acciones) }
                }
            } else if (!estado.cargando) {
                item(key = "pagos") {
                    Box(Modifier.objetivoGuia(ObjetivoGuia.INICIO_PAGOS)) { SeccionPagos(estado, onPagar, onQuitarPago) }
                }
            }
            pista?.let { item(key = "pista") { TarjetaPista(it, onCerrar = { onCerrarPista(it) }) } }
            if (dias.isEmpty() && estado.pagos.isNotEmpty()) {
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
private fun PrimerosPasos(acciones: AccionesInicio) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Para empezar", style = EstilosTexto.tituloSeccion, color = LocalTokens.current.textoPrincipal)
        SuperficiePlana(Modifier.fillMaxWidth(), relleno = PaddingValues()) {
            FilaEnlace(
                VisualCategoria(Icons.Outlined.Payments), "Anota tu dinero",
                "Lo que tienes hoy para tus gastos", acciones.registrarIngreso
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
            TextoDetalle("Nada por pagar este mes.")
        } else {
            TarjetasDePago(estado.pagos, onPagar, onQuitarPago)
        }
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
        m.tipo == TipoMovimiento.YA_AHORRADO -> "Ya ahorrado · ${item.metaNombre}"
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
        // Lo que solo mueve una meta no cambia el dinero diario: se muestra más claro.
        TextoMonto(
            (if (esIngreso || m.tipo == TipoMovimiento.YA_AHORRADO) "+" else "-") + Dinero.formatear(m.montoCentavos),
            color = if (esIngreso || m.tipo == TipoMovimiento.GASTO) t.textoPrincipal else t.textoSecundario
        )
    }
}

// ---------- Previews ----------

private val estadoEjemplo = InicioUiState(
    dineroCentavos = 27_000,
    pagos = listOf(
        PagoPendiente(
            OrigenPago.DEUDA, 1, "Televisor", 2_500, LocalDate.now().minusDays(1), cuota = 4, cuotas = 12,
            categoriaNombre = "Deudas"
        ),
        PagoPendiente(
            OrigenPago.OBLIGACION, 2, "Internet", 3_500, LocalDate.now(), movimientoId = 9,
            pagadoEl = LocalDate.now(), categoriaNombre = "Servicios"
        )
    ),
    movimientos = listOf(
        MovimientoConCategoria(
            Movimiento(1, TipoMovimiento.GASTO, 4_520, "Supermercado", LocalDate.now().toEpochDay(), null),
            "Comida"
        ),
        MovimientoConCategoria(
            Movimiento(2, TipoMovimiento.INGRESO, 75_000, "Sueldo", LocalDate.now().toEpochDay(), null),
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
            ContenidoInicio(estadoEjemplo, {}, {}, {}, {}, {}, AccionesInicio())
        }
    }
}
