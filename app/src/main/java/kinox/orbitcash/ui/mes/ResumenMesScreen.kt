package kinox.orbitcash.ui.mes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kinox.orbitcash.data.entity.GastoPorCategoria
import kinox.orbitcash.domain.Dinero
import kinox.orbitcash.domain.Periodo
import kinox.orbitcash.domain.ResumenPeriodo
import kinox.orbitcash.ui.components.BarraProgreso
import kinox.orbitcash.ui.components.BotonTexto
import kinox.orbitcash.ui.components.DivisorFila
import kinox.orbitcash.ui.components.EstadoVacio
import kinox.orbitcash.ui.components.IconoCategoria
import kinox.orbitcash.ui.components.LocalCifrasOcultas
import kinox.orbitcash.ui.components.MontoGrande
import kinox.orbitcash.ui.components.PantallaApp
import kinox.orbitcash.ui.components.RaizApp
import kinox.orbitcash.ui.components.SelectorFechas
import kinox.orbitcash.ui.components.SuperficiePlana
import kinox.orbitcash.ui.components.TextoDetalle
import kinox.orbitcash.ui.components.TextoMonto
import kinox.orbitcash.ui.components.VisualCategoria
import kinox.orbitcash.ui.components.estaDesplazada
import kinox.orbitcash.ui.components.ocultarCifras
import kinox.orbitcash.ui.components.rellenoLista
import kinox.orbitcash.ui.components.visualDeCategoria
import kinox.orbitcash.ui.theme.EstilosTexto
import kinox.orbitcash.ui.theme.GastosTheme
import kinox.orbitcash.ui.theme.LocalTokens
import kotlin.math.roundToInt

@Composable
fun ResumenMesScreen(
    onRegistrar: () -> Unit,
    vm: ResumenMesViewModel = viewModel(factory = ResumenMesViewModel.Factory)
) {
    val estado by vm.uiState.collectAsStateWithLifecycle()
    ContenidoResumenMes(estado, vm::mesAnterior, vm::mesSiguiente, vm::irAlMesActual, onRegistrar)
}

@Composable
private fun ContenidoResumenMes(
    estado: ResumenMesUiState,
    onAnterior: () -> Unit,
    onSiguiente: () -> Unit,
    onActual: () -> Unit,
    onRegistrar: () -> Unit
) {
    val lista = rememberLazyListState()
    PantallaApp(
        titulo = "Resumen",
        conVidrio = lista.estaDesplazada(),
        enLugarDelTitulo = { SelectorFechas(estado.titulo, estado.rango, "Mes", onAnterior, onSiguiente) }
    ) { relleno ->
        LazyColumn(
            state = lista,
            modifier = Modifier.fillMaxSize(),
            contentPadding = rellenoLista(relleno),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "monto") {
                MontoGrande(
                    "Gastaste",
                    estado.gastosCentavos,
                    when {
                        estado.ingresosCentavos == 0L -> "en ${estado.nombreMes}"
                        estado.esMesActual -> "de ${Dinero.formatear(estado.ingresosCentavos)} que entraron este mes"
                        else -> "de ${Dinero.formatear(estado.ingresosCentavos)} que entraron en ${estado.nombreMes}"
                    }
                )
            }
            if (estado.ingresosCentavos > 0 || estado.gastosCentavos > 0) {
                item(key = "totales") { TarjetaTotales(estado) }
            }
            if (estado.categorias.isNotEmpty()) {
                item(key = "titulo categorias") { TituloSeccion("Gastos por categoría") }
                item(key = "categorias") { BloqueCategorias(estado) }
            } else if (!estado.cargando) {
                item(key = "vacio") {
                    EstadoVacio(
                        Icons.Outlined.BarChart,
                        if (estado.esMesActual) "Sin gastos este mes" else "Sin gastos en ${estado.nombreMes}",
                        "Cuando registres uno, aquí verás en qué se va tu dinero.",
                        accion = "Registrar gasto".takeIf { estado.esMesActual },
                        onAccion = onRegistrar
                    )
                }
            }
            // Con un solo pago al mes repetiría lo de arriba.
            if (estado.periodos.size > 1 && estado.categorias.isNotEmpty()) {
                item(key = "titulo periodos") { TituloSeccion("Por quincena") }
                item(key = "periodos") { BloquePeriodos(estado.periodos) }
            }
            if (!estado.esMesActual) {
                item(key = "actual") {
                    BotonTexto("Ir al mes actual", onActual, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun TarjetaTotales(estado: ResumenMesUiState) {
    SuperficiePlana(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Dato("Ingresos", estado.ingresosCentavos, Modifier.weight(1f))
            Dato("Gastos", estado.gastosCentavos, Modifier.weight(1f))
            Dato("Balance", estado.balanceCentavos, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Dato(etiqueta: String, centavos: Long, modifier: Modifier) {
    val texto = Dinero.formatear(centavos)
    Column(modifier) {
        TextoDetalle(etiqueta)
        // Se encoge para que los montos grandes quepan en una columna angosta.
        BasicText(
            if (LocalCifrasOcultas.current) ocultarCifras(texto) else texto,
            style = EstilosTexto.montoLista.copy(color = LocalTokens.current.textoPrincipal),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 16.sp)
        )
    }
}

@Composable
private fun TituloSeccion(texto: String) {
    Text(texto, style = EstilosTexto.tituloSeccion, color = LocalTokens.current.textoPrincipal)
}

/**
 * Barras horizontales ordenadas de mayor a menor, en un solo color: comparan mejor que una dona y
 * cada fila lleva su nombre, monto y porcentaje, así que el color nunca es la única pista.
 */
@Composable
private fun BloqueCategorias(estado: ResumenMesUiState) {
    val total = estado.categorias.sumOf { it.totalCentavos }.coerceAtLeast(1)
    val mayor = estado.categorias.maxOf { it.totalCentavos }.coerceAtLeast(1)
    SuperficiePlana(Modifier.fillMaxWidth(), relleno = PaddingValues()) {
        estado.categorias.forEachIndexed { i, categoria ->
            key(categoria.nombre, categoria.esAhorro) {
                if (i > 0) DivisorFila()
                FilaCategoria(categoria, total, mayor)
            }
        }
    }
}

@Composable
private fun FilaCategoria(categoria: GastoPorCategoria, total: Long, mayor: Long) {
    val t = LocalTokens.current
    val nombre = when {
        categoria.esAhorro -> "Ahorro en metas"
        else -> categoria.nombre ?: "Sin categoría"
    }
    val visual = if (categoria.esAhorro) {
        VisualCategoria(Icons.Outlined.Savings)
    } else {
        visualDeCategoria(categoria.nombre, categoria.icono)
    }
    val porcentaje = (categoria.totalCentavos * 100.0 / total).roundToInt()
    val monto = Dinero.formatear(categoria.totalCentavos)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            // Un lector de pantalla oye la fila completa en vez de piezas sueltas.
            .clearAndSetSemantics { contentDescription = "$nombre, $monto, $porcentaje por ciento del mes" },
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconoCategoria(visual)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(nombre, style = EstilosTexto.cuerpo, color = t.textoPrincipal, modifier = Modifier.weight(1f))
                TextoMonto(monto)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                // El largo se mide contra la categoría mayor para que las barras se comparen entre sí.
                BarraProgreso(
                    fraccion = categoria.totalCentavos.toFloat() / mayor,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(12.dp))
                Box(Modifier.widthIn(min = 36.dp), contentAlignment = Alignment.CenterEnd) { TextoDetalle("$porcentaje %") }
            }
        }
    }
}

@Composable
private fun BloquePeriodos(periodos: List<PeriodoDelMes>) {
    val t = LocalTokens.current
    SuperficiePlana(Modifier.fillMaxWidth(), relleno = PaddingValues()) {
        periodos.forEachIndexed { i, q ->
            if (i > 0) {
                Box(
                    Modifier
                        .padding(start = 20.dp)
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(t.divisor)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "${q.periodo.numero}.ª quincena",
                        style = EstilosTexto.cuerpo,
                        color = t.textoPrincipal
                    )
                    TextoDetalle(q.rango)
                }
                Column(horizontalAlignment = Alignment.End) {
                    // Sin signo cuando es 0, para no mostrar "-$0.00".
                    val ingresos = q.resumen.ingresosCentavos
                    val gastos = q.resumen.gastosCentavos
                    TextoMonto((if (ingresos > 0) "+" else "") + Dinero.formatear(ingresos))
                    TextoMonto((if (gastos > 0) "-" else "") + Dinero.formatear(gastos))
                }
            }
        }
    }
}

// ---------- Previews ----------

private val estadoEjemplo = ResumenMesUiState(
    titulo = "Noviembre 2026",
    rango = "1–30 nov",
    nombreMes = "noviembre",
    periodos = listOf(
        PeriodoDelMes(Periodo(2026, 11, 1), "1–12 nov", ResumenPeriodo(27_500, 18_000)),
        PeriodoDelMes(Periodo(2026, 11, 2), "13–30 nov", ResumenPeriodo(27_500, 9_500))
    ),
    categorias = listOf(
        GastoPorCategoria("Vivienda", null, false, 12_000),
        GastoPorCategoria("Comida", null, false, 8_500),
        GastoPorCategoria(null, null, true, 4_000),
        GastoPorCategoria("Transporte", null, false, 3_000)
    ),
    cargando = false
)

@PreviewLightDark
@Composable
private fun PreviewResumenMes() {
    GastosTheme {
        RaizApp {
            ContenidoResumenMes(estadoEjemplo, {}, {}, {}, {})
        }
    }
}
