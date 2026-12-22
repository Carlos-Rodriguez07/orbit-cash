package com.carlos.gastosquincena.ui.inicio

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material.icons.outlined.EventAvailable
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.carlos.gastosquincena.data.entity.Movimiento
import com.carlos.gastosquincena.data.entity.MovimientoConCategoria
import com.carlos.gastosquincena.data.entity.TipoMovimiento
import com.carlos.gastosquincena.domain.DiaDeActividad
import com.carlos.gastosquincena.domain.Dinero
import com.carlos.gastosquincena.domain.OrigenPago
import com.carlos.gastosquincena.domain.PagoPendiente
import com.carlos.gastosquincena.domain.Periodo
import com.carlos.gastosquincena.domain.Pista
import com.carlos.gastosquincena.domain.ResumenPeriodo
import com.carlos.gastosquincena.domain.porDia
import com.carlos.gastosquincena.domain.tituloDelDia
import com.carlos.gastosquincena.ui.components.AvisoDeshacer
import com.carlos.gastosquincena.ui.components.BarraProgreso
import com.carlos.gastosquincena.ui.components.ChipAccion
import com.carlos.gastosquincena.ui.components.DialogoVidrio
import com.carlos.gastosquincena.ui.components.DivisorFila
import com.carlos.gastosquincena.ui.components.EstadoVacio
import com.carlos.gastosquincena.ui.components.FabVidrio
import com.carlos.gastosquincena.ui.components.FilaDeslizable
import com.carlos.gastosquincena.ui.components.FilaLista
import com.carlos.gastosquincena.ui.components.LocalCifrasOcultas
import com.carlos.gastosquincena.ui.components.MontoAnimado
import com.carlos.gastosquincena.ui.components.PantallaApp
import com.carlos.gastosquincena.ui.components.RaizApp
import com.carlos.gastosquincena.ui.components.SuperficiePlana
import com.carlos.gastosquincena.ui.components.SuperficieVidrio
import com.carlos.gastosquincena.ui.components.TextoDetalle
import com.carlos.gastosquincena.ui.components.TextoMonto
import com.carlos.gastosquincena.ui.components.estaDesplazada
import com.carlos.gastosquincena.ui.components.ocultarCifras
import com.carlos.gastosquincena.ui.components.rellenoLista
import com.carlos.gastosquincena.ui.components.visualDeCategoria
import com.carlos.gastosquincena.ui.theme.EstilosTexto
import com.carlos.gastosquincena.ui.theme.GastosTheme
import com.carlos.gastosquincena.ui.theme.LocalTokens
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val formatoDia = DateTimeFormatter.ofPattern("EEE d", Locale("es"))
private val formatoDisponible = DateTimeFormatter.ofPattern("d MMM", Locale("es"))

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
        accion = {
            IconButton(onClick = onAbrirMas) {
                Icon(
                    Icons.Outlined.Settings,
                    contentDescription = "Más",
                    tint = LocalTokens.current.textoSecundario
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
            item { SelectorPeriodo(estado, onAnterior, onSiguiente, onHoy, onIniciarHoy, onDeshacerAdelanto) }
            item { TarjetaResumen(estado, onAlternarCifras) }
            pista?.let { item(key = "pista") { TarjetaPista(it, onCerrar = { onCerrarPista(it) }) } }
            item { TituloSeccion("Próximos pagos") }
            item { BloquePagos(estado, onPagar, onQuitarPago, onNuevoPagoFijo) }
            item { TituloSeccion("Actividad") }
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
private fun SelectorPeriodo(
    estado: InicioUiState,
    onAnterior: () -> Unit,
    onSiguiente: () -> Unit,
    onHoy: () -> Unit,
    onIniciarHoy: () -> Unit,
    onDeshacerAdelanto: () -> Unit
) {
    val t = LocalTokens.current
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onAnterior) {
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                contentDescription = "${estado.periodo.tipo.nombre.replaceFirstChar { it.uppercase() }} anterior",
                tint = t.textoPrincipal
            )
        }
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(estado.periodo.etiqueta(), style = EstilosTexto.cuerpo, color = t.textoPrincipal)
            TextoDetalle(estado.rango)
            if (estado.puedeIniciarHoy) {
                // Cuando el pago llega antes (feriado, Semana Santa, adelanto de la empresa).
                TextoDetalle("¿Ya te pagaron?")
                ChipAccion("Iniciar ${estado.periodo.tipo.este} hoy", onIniciarHoy)
            }
            if (estado.adelantoManual) {
                EnlaceAccion("Deshacer inicio adelantado", onDeshacerAdelanto)
            }
            if (!estado.esActual) {
                EnlaceAccion("Ir a la actual", onHoy)
            }
        }
        IconButton(onClick = onSiguiente) {
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = "${estado.periodo.tipo.nombre.replaceFirstChar { it.uppercase() }} siguiente",
                tint = t.textoPrincipal
            )
        }
    }
}

@Composable
private fun EnlaceAccion(texto: String, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(percent = 50))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(texto, style = EstilosTexto.detalle, color = LocalTokens.current.acento)
    }
}

@Composable
private fun TarjetaResumen(estado: InicioUiState, onAlternarCifras: () -> Unit) {
    val t = LocalTokens.current
    val ocultas = LocalCifrasOcultas.current
    SuperficieVidrio(Modifier.fillMaxWidth()) {
        val falta = estado.teQuedanCentavos < 0
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(
                    onClickLabel = if (ocultas) "Mostrar las cifras" else "Ocultar las cifras",
                    role = Role.Button,
                    onClick = onAlternarCifras
                )
        ) {
            TextoDetalle(if (falta) "Te faltan" else "Te quedan")
            MontoAnimado(
                Dinero.formatear(abs(estado.teQuedanCentavos)),
                color = if (falta) t.gasto else t.textoPrincipal,
                estilo = EstilosTexto.montoHero
            )
            TextoDetalle(
                when {
                    ocultas -> "Toca para mostrar las cifras"
                    estado.pendienteCentavos > 0 -> "después de pagar lo pendiente"
                    else -> "después de tus gastos"
                }
            )
        }
        Spacer(Modifier.height(12.dp))
        // Porción del ingreso ya comprometida; pasa a color de gasto cuando no alcanza.
        BarraProgreso(
            estado.fraccionUsada,
            color = if (estado.fraccionUsada > 1f) t.gasto else t.acento
        )
        Spacer(Modifier.height(16.dp))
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
private fun TituloSeccion(texto: String) {
    Text(texto, style = EstilosTexto.tituloSeccion, color = LocalTokens.current.textoSecundario)
}

@Composable
private fun BloquePagos(
    estado: InicioUiState,
    onPagar: (PagoPendiente) -> Unit,
    onQuitarPago: (PagoPendiente) -> Unit,
    onNuevoPagoFijo: () -> Unit
) {
    val pagos = estado.pagos
    if (pagos.isEmpty()) {
        if (estado.cargando) return
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            EstadoVacio(Icons.Outlined.EventAvailable, "Nada por pagar en ${estado.periodo.tipo.este}")
            EnlaceAccion("Agregar un pago fijo", onNuevoPagoFijo)
        }
        return
    }
    SuperficiePlana(Modifier.fillMaxWidth(), relleno = PaddingValues()) {
        pagos.forEachIndexed { i, pago ->
            key(pago.origen, pago.refId, pago.vez) {
                if (i > 0) DivisorFila()
                FilaPago(pago, onPagar = { onPagar(pago) }, onQuitarPago = { onQuitarPago(pago) })
            }
        }
    }
}

@Composable
private fun FilaPago(pago: PagoPendiente, onPagar: () -> Unit, onQuitarPago: () -> Unit) {
    val t = LocalTokens.current
    val hoy = LocalDate.now()
    val vencido = !pago.pagado && pago.vence.isBefore(hoy)
    val tipo = if (pago.origen == OrigenPago.DEUDA) "Deuda" else "Fijo"
    val vibracion = LocalHapticFeedback.current
    var enviado by remember(pago.pagado) { mutableStateOf(false) }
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
            AnimatedContent(
                targetState = pago.pagado,
                transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.7f)) togetherWith fadeOut() },
                contentAlignment = Alignment.CenterEnd,
                label = "pago"
            ) { pagado ->
                when {
                    pagado -> EtiquetaPagado(onQuitarPago)
                    pago.sePuedePagar(hoy) -> ChipAccion(
                        "Pagar",
                        // Mientras se anima, este botón sigue en pantalla: un segundo toque no debe pagar otra vez.
                        onClick = {
                            if (!pago.pagado && !enviado) {
                                enviado = true
                                vibracion.performHapticFeedback(HapticFeedbackType.Confirm)
                                onPagar()
                            }
                        }
                    )
                    else -> Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                        TextoDetalle("Disponible el ${pago.disponibleDesde.format(formatoDisponible).replace(".", "")}")
                    }
                }
            }
        }
    }
}

/** Tocar "Pagado" permite deshacer el pago. */
@Composable
private fun EtiquetaPagado(onQuitarPago: () -> Unit) {
    val t = LocalTokens.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .clickable(onClickLabel = "Quitar pago", role = Role.Button, onClick = onQuitarPago)
            .heightIn(min = 48.dp)
            .padding(start = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.Check, contentDescription = null, tint = t.ingreso, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        TextoDetalle("Pagado", color = t.ingreso)
        Spacer(Modifier.width(8.dp))
        TextoDetalle("Quitar", color = t.acento)
    }
}

@Composable
private fun BloqueDia(
    dia: DiaDeActividad,
    onEliminar: (MovimientoConCategoria) -> Unit,
    onEditar: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextoDetalle(tituloDelDia(dia.fecha, LocalDate.now()))
        SuperficiePlana(Modifier.fillMaxWidth(), relleno = PaddingValues()) {
            dia.movimientos.forEachIndexed { i, item ->
                key(item.movimiento.id) {
                    if (i > 0) DivisorFila()
                    FilaDeslizable("Eliminar ${item.movimiento.descripcion}", onEliminar = { onEliminar(item) }) {
                        FilaMovimiento(item, onEditar = { onEditar(item.movimiento.id) })
                    }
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
        detalle = { TextoDetalle(origen) }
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
