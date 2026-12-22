package kinox.orbitcash.ui.inicio

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Settings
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
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kinox.orbitcash.data.entity.Movimiento
import kinox.orbitcash.data.entity.MovimientoConCategoria
import kinox.orbitcash.data.entity.TipoMovimiento
import kinox.orbitcash.domain.DiaDeActividad
import kinox.orbitcash.domain.Dinero
import kinox.orbitcash.domain.OrigenPago
import kinox.orbitcash.domain.PagoPendiente
import kinox.orbitcash.domain.Pista
import kinox.orbitcash.domain.ResumenPeriodo
import kinox.orbitcash.domain.porDia
import kinox.orbitcash.domain.tituloDelDia
import kinox.orbitcash.ui.components.AvisoDeshacer
import kinox.orbitcash.ui.components.ChipAccion
import kinox.orbitcash.ui.components.DialogoVidrio
import kinox.orbitcash.ui.components.EstadoVacio
import kinox.orbitcash.ui.components.FilaDeslizable
import kinox.orbitcash.ui.components.FilaLista
import kinox.orbitcash.ui.components.LocalCifrasOcultas
import kinox.orbitcash.ui.components.PantallaApp
import kinox.orbitcash.ui.components.RaizApp
import kinox.orbitcash.ui.components.SuperficiePlana
import kinox.orbitcash.ui.components.TextoDetalle
import kinox.orbitcash.ui.components.TextoMonto
import kinox.orbitcash.ui.components.estaDesplazada
import kinox.orbitcash.ui.components.ocultarCifras
import kinox.orbitcash.ui.components.rellenoLista
import kinox.orbitcash.ui.components.visualDeCategoria
import kinox.orbitcash.ui.theme.EstilosTexto
import kinox.orbitcash.ui.theme.GastosTheme
import kinox.orbitcash.ui.theme.LocalTokens
import java.time.LocalDate

private val SeparacionBloques = 16.dp

private const val MILIS_PARA_DESHACER = 6_000L

@Composable
fun InicioScreen(
    onEditarMovimiento: (Long) -> Unit,
    onAbrirMas: () -> Unit,
    onNuevoPagoFijo: () -> Unit,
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
        onEliminar = { vm.eliminar(it, milisParaDeshacer) },
        onEditar = onEditarMovimiento,
        onAbrirMas = onAbrirMas,
        onNuevoPagoFijo = onNuevoPagoFijo,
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
        DialogoVidrio(
            titulo = "¿Quitar pago?",
            textoConfirmar = "Quitar pago",
            onConfirmar = { vm.quitarPago(pago); aQuitar = null },
            onCancelar = { aQuitar = null }
        ) {
            Text(
                "Se elimina el gasto de ${Dinero.formatear(pago.montoCentavos)} de \"${pago.nombre}\" " +
                    if (pago.origen == OrigenPago.DEUDA) {
                        "y el saldo de la deuda vuelve a subir."
                    } else {
                        "y vuelve a quedar pendiente."
                    },
                style = EstilosTexto.cuerpo
            )
        }
    }

    aviso?.let {
        DialogoVidrio(
            titulo = it.titulo,
            textoConfirmar = "Entendido",
            onConfirmar = vm::cerrarAviso,
            onCancelar = vm::cerrarAviso
        ) {
            Text(it.mensaje, style = EstilosTexto.cuerpo)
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
    onNuevoPagoFijo: () -> Unit,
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
        enLugarDelTitulo = { SelectorPeriodo(estado, onAnterior, onSiguiente) },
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
            item(key = "cabecera") {
                CabeceraInicio(
                    estado, relleno.calculateTopPadding(), onAlternarCifras, onPagar, onQuitarPago, onNuevoPagoFijo
                )
            }
            if (estado.puedeIniciarHoy || estado.adelantoManual || !estado.esActual) {
                item(key = "periodo") { AccionesPeriodo(estado, onHoy, onIniciarHoy, onDeshacerAdelanto) }
            }
            item(key = "resumen") { TarjetaResumen(estado) }
            pista?.let { item(key = "pista") { TarjetaPista(it, onCerrar = { onCerrarPista(it) }) } }
            if (dias.isEmpty() && !estado.cargando) {
                item {
                    EstadoVacio(
                        Icons.AutoMirrored.Outlined.ReceiptLong,
                        "Aún no hay actividad. Toca + para registrar un gasto."
                    )
                }
            }
            items(dias, key = { it.fecha.toEpochDay() }) { dia -> BloqueDia(dia, onEliminar, onEditar) }
        }
    }
}

@Composable
private fun RowScope.SelectorPeriodo(estado: InicioUiState, onAnterior: () -> Unit, onSiguiente: () -> Unit) {
    val t = LocalTokens.current
    val nombre = estado.periodo.tipo.nombre.replaceFirstChar { it.uppercase() }
    // Alinea la flecha con el margen: el botón mide 48dp y el ícono, 24dp.
    IconButton(onClick = onAnterior, modifier = Modifier.offset(x = (-12).dp)) {
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, "$nombre anterior", tint = t.textoPrincipal)
    }
    Column(Modifier.weight(1f).offset(x = (-8).dp), horizontalAlignment = Alignment.CenterHorizontally) {
        BasicText(
            estado.periodo.etiqueta(),
            style = EstilosTexto.boton.copy(color = t.textoPrincipal),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 15.sp)
        )
        TextoDetalle(estado.rango, color = t.sobreLuz)
    }
    IconButton(onClick = onSiguiente, modifier = Modifier.offset(x = (-4).dp)) {
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, "$nombre siguiente", tint = t.textoPrincipal)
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
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (estado.puedeIniciarHoy) {
            // Cuando el pago llega antes (feriado, Semana Santa, adelanto de la empresa).
            TextoDetalle("¿Ya te pagaron?")
            ChipAccion("Iniciar ${estado.periodo.tipo.este} hoy", onIniciarHoy)
        }
        if (estado.adelantoManual) EnlaceAccion("Deshacer inicio adelantado", onDeshacerAdelanto)
        if (!estado.esActual) EnlaceAccion("Ir a la actual", onHoy)
    }
}

@Composable
internal fun EnlaceAccion(texto: String, onClick: () -> Unit, color: Color = LocalTokens.current.acento) {
    Box(
        Modifier
            .clip(RoundedCornerShape(percent = 50))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(texto, style = EstilosTexto.detalle, color = color)
    }
}

@Composable
private fun TarjetaResumen(estado: InicioUiState) {
    val t = LocalTokens.current
    SuperficiePlana(Modifier.fillMaxWidth(), relleno = PaddingValues(horizontal = 20.dp, vertical = 16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ColumnaDato("Ingresos", estado.resumen.ingresosCentavos, t.ingreso, Modifier.weight(1f))
            ColumnaDato("Gastos", estado.resumen.gastosCentavos, t.gasto, Modifier.weight(1f))
            ColumnaDato("Por pagar", estado.pendienteCentavos, t.pendiente, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ColumnaDato(etiqueta: String, centavos: Long, color: Color, modifier: Modifier) {
    Column(modifier) {
        TextoDetalle(etiqueta)
        // Se encoge para que los montos grandes quepan en una columna angosta.
        BasicText(
            text = Dinero.formatear(centavos).let { if (LocalCifrasOcultas.current) ocultarCifras(it) else it },
            style = EstilosTexto.montoLista.copy(color = color),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 15.sp)
        )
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
            EnlaceAccion("Entendido", onCerrar)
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
        // Lo gastado desde una meta ya se descontó al aportarlo: se muestra sin color de gasto.
        TextoMonto(
            (if (esIngreso) "+" else "-") + Dinero.formatear(m.montoCentavos),
            color = when (m.tipo) {
                TipoMovimiento.INGRESO -> t.ingreso
                TipoMovimiento.GASTO -> t.gasto
                TipoMovimiento.GASTO_META -> t.textoSecundario
            }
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
            ContenidoInicio(estadoEjemplo, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
        }
    }
}
