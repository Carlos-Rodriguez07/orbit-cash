package kinox.orbitcash.ui.pagos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kinox.orbitcash.data.AppDatabase
import kinox.orbitcash.data.entity.Obligacion
import kinox.orbitcash.domain.DeudaEnCuotas
import kinox.orbitcash.domain.Dinero
import kinox.orbitcash.domain.Guia
import kinox.orbitcash.domain.ObjetivoGuia
import kinox.orbitcash.domain.PagoPendiente
import kinox.orbitcash.ui.components.BarraProgreso
import kinox.orbitcash.ui.components.BloquePlegable
import kinox.orbitcash.ui.components.BotonPrincipal
import kinox.orbitcash.ui.components.BotonTexto
import kinox.orbitcash.ui.components.DialogoApp
import kinox.orbitcash.ui.components.DivisorFila
import kinox.orbitcash.ui.components.FilaEnlace
import kinox.orbitcash.ui.components.FilaLista
import kinox.orbitcash.ui.components.IconoCategoria
import kinox.orbitcash.ui.components.MontoGrande
import kinox.orbitcash.ui.components.PantallaApp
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
import kinox.orbitcash.ui.theme.LocalTokens

/** Todo lo que se paga cada mes: las deudas por cuotas, que se terminan, y los pagos fijos, que no. */
@Composable
fun PagosScreen(
    onNuevaDeuda: () -> Unit,
    onEditarDeuda: (Long) -> Unit,
    onNuevoFijo: () -> Unit,
    onEditarFijo: (Long) -> Unit,
    vm: PagosViewModel = viewModel(factory = PagosViewModel.Factory)
) {
    val estado by vm.uiState.collectAsStateWithLifecycle()
    var aPagar by remember { mutableStateOf<PagoPendiente?>(null) }
    var cuotasInactivasVisibles by rememberSaveable { mutableStateOf(false) }
    var fijosInactivosVisibles by rememberSaveable { mutableStateOf(false) }
    val lista = rememberLazyListState()
    lista.subirParaLaGuia(Guia.PAGOS)

    PantallaApp(titulo = "Pagos", conVidrio = lista.estaDesplazada()) { relleno ->
        LazyColumn(
            state = lista,
            modifier = Modifier.fillMaxSize(),
            contentPadding = rellenoLista(relleno),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Vacío mientras se leen los datos, para no mostrar un instante que no hay nada.
            if (estado.cargando) return@LazyColumn
            item(key = "monto") {
                MontoGrande(
                    "Pagas al mes", estado.cuotasAlMesCentavos + estado.fijosAlMesCentavos, estado.detalleDelTotal(),
                    Modifier.objetivoGuia(ObjetivoGuia.PAGOS_MONTO)
                )
            }

            item(key = "titulo cuotas") { TituloGrupo("Cuotas", "Agregar cuotas", onNuevaDeuda, ObjetivoGuia.PAGOS_CUOTAS) }
            if (estado.cuotas.isEmpty()) {
                item(key = "sin cuotas") {
                    SuperficiePlana(Modifier.fillMaxWidth()) {
                        TextoDetalle("Lo que compraste a plazos, como un televisor. Verás cuánto llevas pagado y cuánto te falta.")
                    }
                }
            }
            items(estado.cuotas, key = { "cuota ${it.deuda.id}" }) { deuda ->
                TarjetaCuotas(deuda, onEditar = { onEditarDeuda(deuda.deuda.id) }, onPagar = { aPagar = deuda.proxima })
            }
            if (estado.cuotasInactivas.isNotEmpty()) {
                item(key = "cuotas inactivas") {
                    BloquePlegable(
                        "Terminadas y ocultas (${estado.cuotasInactivas.size})", cuotasInactivasVisibles,
                        onAlternar = { cuotasInactivasVisibles = !cuotasInactivasVisibles }
                    ) {
                        estado.cuotasInactivas.forEach { deuda ->
                            key(deuda.deuda.id) {
                                DivisorFila()
                                FilaCuotasInactiva(deuda, onReactivar = { vm.reactivar(deuda.deuda) })
                            }
                        }
                    }
                }
            }

            item(key = "titulo fijos") { TituloGrupo("Fijos", "Agregar pago fijo", onNuevoFijo, ObjetivoGuia.PAGOS_FIJOS) }
            item(key = "fijos") {
                if (estado.fijos.isEmpty()) {
                    SuperficiePlana(Modifier.fillMaxWidth()) {
                        TextoDetalle("Lo que pagas todos los meses, como la luz, el internet o el alquiler.")
                    }
                } else {
                    SuperficiePlana(Modifier.fillMaxWidth(), relleno = PaddingValues()) {
                        estado.fijos.forEachIndexed { i, fijo ->
                            key(fijo.obligacion.id) {
                                if (i > 0) DivisorFila()
                                FilaFijo(fijo, estado.visual(fijo.obligacion), onClick = { onEditarFijo(fijo.obligacion.id) })
                            }
                        }
                    }
                }
            }
            if (estado.fijosInactivos.isNotEmpty()) {
                item(key = "fijos inactivos") {
                    BloquePlegable(
                        "Ocultos (${estado.fijosInactivos.size})", fijosInactivosVisibles,
                        onAlternar = { fijosInactivosVisibles = !fijosInactivosVisibles }
                    ) {
                        estado.fijosInactivos.forEach { obligacion ->
                            key(obligacion.id) {
                                DivisorFila()
                                FilaFijoInactivo(obligacion, estado.visual(obligacion), onReactivar = { vm.reactivar(obligacion) })
                            }
                        }
                    }
                }
            }
        }
    }

    aPagar?.let { pago ->
        DialogoPagar(
            pago, estado.dineroCentavos,
            onConfirmar = { vm.pagar(pago); aPagar = null },
            onCancelar = { aPagar = null }
        )
    }
}

private val formatoFecha = DateTimeFormatter.ofPattern("d MMM", Locale("es"))

/** "Vence el 10 ene" o "Venció el 10 ene". */
private fun textoVence(vence: LocalDate): String = when {
    vence == LocalDate.now() -> "Vence hoy"
    else -> (if (vence.isBefore(LocalDate.now())) "Venció" else "Vence") + " el " + vence.format(formatoFecha).replace(".", "")
}

private fun PagosUiState.detalleDelTotal(): String = when {
    cuotas.isEmpty() && fijos.isEmpty() -> "Agrega lo que pagas cada mes y te recordamos la fecha"
    cuotas.isEmpty() -> "en pagos fijos"
    fijos.isEmpty() -> "en cuotas"
    else -> "${Dinero.formatear(cuotasAlMesCentavos)} en cuotas y ${Dinero.formatear(fijosAlMesCentavos)} en fijos"
}

private fun PagosUiState.visual(obligacion: Obligacion): VisualCategoria =
    categorias[obligacion.categoriaId]?.let { visualDeCategoria(it.nombre, it.icono) }
        ?: VisualCategoria(Icons.Outlined.EventRepeat)

@Composable
private fun TituloGrupo(titulo: String, accion: String, onAgregar: () -> Unit, objetivo: ObjetivoGuia) {
    val t = LocalTokens.current
    Row(Modifier.fillMaxWidth().objetivoGuia(objetivo), verticalAlignment = Alignment.CenterVertically) {
        Text(titulo, style = EstilosTexto.tituloSeccion, color = t.textoPrincipal, modifier = Modifier.weight(1f))
        BotonTexto(accion, onAgregar, Modifier.offset(x = 12.dp), icono = Icons.Outlined.Add)
    }
}

@Composable
private fun TarjetaCuotas(item: DeudaEnCuotas, onEditar: () -> Unit, onPagar: () -> Unit) {
    val t = LocalTokens.current
    val vence = item.proxima?.vence ?: return
    val vencida = vence.isBefore(LocalDate.now())
    SuperficiePlana(
        Modifier.fillMaxWidth(),
        relleno = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp),
        etiquetaClic = "Editar",
        onClick = onEditar
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            IconoCategoria(visualDeCategoria(AppDatabase.CATEGORIA_DEUDAS))
            Column(Modifier.weight(1f)) {
                Text(item.deuda.nombre, style = EstilosTexto.cuerpo, color = t.textoPrincipal)
                TextoDetalle(
                    textoVence(vence),
                    color = if (vencida) t.textoPrincipal else t.textoSecundario,
                    peso = if (vencida) FontWeight.ExtraBold else null
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                TextoMonto(Dinero.formatear(item.deuda.cuotaCentavos), estilo = EstilosTexto.montoFila)
                TextoDetalle("al mes")
            }
        }
        Row(
            Modifier.padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BarraProgreso(item.pagadas.toFloat() / item.deuda.meses, Modifier.weight(1f), alto = 8.dp)
            TextoDetalle("${item.porcentaje} % pagado")
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            TextoDetalle("${item.pagadas} de ${item.deuda.meses} cuotas")
            TextoDetalle("Faltan ${Dinero.formatear(item.faltanCentavos)}")
        }
        BotonPrincipal("Pagar cuota", onPagar, Modifier.fillMaxWidth().padding(top = 10.dp), compacto = true)
    }
}

/** Dice con cuánto se queda, porque el dinero baja en el momento de pagar. */
@Composable
private fun DialogoPagar(pago: PagoPendiente, dineroCentavos: Long, onConfirmar: () -> Unit, onCancelar: () -> Unit) {
    val alcanza = dineroCentavos >= pago.montoCentavos
    DialogoApp(
        titulo = if (alcanza) "¿Pagar cuota?" else "No te alcanza",
        textoConfirmar = if (alcanza) "Pagar" else "Pagar igual",
        onConfirmar = onConfirmar,
        onCancelar = onCancelar
    ) {
        val monto = Dinero.formatear(pago.montoCentavos)
        val tienes = Dinero.formatear(dineroCentavos)
        TextoDialogo(
            if (alcanza) {
                "Cuota ${pago.cuota} de ${pago.cuotas} de \"${pago.nombre}\": $monto. " +
                    "Tienes $tienes y te quedarán ${Dinero.formatear(dineroCentavos - pago.montoCentavos)}."
            } else {
                "Tienes $tienes y la cuota de \"${pago.nombre}\" es de $monto. " +
                    "Si ya la pagaste con otro dinero, puedes anotarla igual."
            }
        )
    }
}

@Composable
private fun FilaCuotasInactiva(item: DeudaEnCuotas, onReactivar: () -> Unit) {
    FilaLista(
        visual = visualDeCategoria(AppDatabase.CATEGORIA_DEUDAS),
        titulo = item.deuda.nombre,
        detalle = {
            TextoDetalle(if (item.terminada) "¡Terminada! ${item.deuda.meses} cuotas" else "Oculta · ${item.pagadas} de ${item.deuda.meses} cuotas")
        }
    ) {
        Column(horizontalAlignment = Alignment.End) {
            TextoMonto(Dinero.formatear(item.totalCentavos))
            if (!item.terminada) BotonTexto("Reactivar", onReactivar)
        }
    }
}

@Composable
private fun FilaFijo(fijo: FijoConFecha, visual: VisualCategoria, onClick: () -> Unit) {
    val t = LocalTokens.current
    val vencido = fijo.vence.isBefore(LocalDate.now())
    FilaEnlace(
        visual, fijo.obligacion.nombre, textoVence(fijo.vence), onClick, etiquetaClic = "Editar",
        colorDetalle = if (vencido) t.textoPrincipal else t.textoSecundario
    ) {
        TextoMonto(Dinero.formatear(fijo.obligacion.montoCentavos), estilo = EstilosTexto.montoFila)
    }
}

@Composable
private fun FilaFijoInactivo(obligacion: Obligacion, visual: VisualCategoria, onReactivar: () -> Unit) {
    FilaLista(visual, obligacion.nombre, detalle = { TextoDetalle("Cada mes, el día ${obligacion.diaVencimiento}") }) {
        Column(horizontalAlignment = Alignment.End) {
            TextoMonto(Dinero.formatear(obligacion.montoCentavos))
            BotonTexto("Reactivar", onReactivar)
        }
    }
}
