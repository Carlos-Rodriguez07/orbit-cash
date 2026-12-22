package com.carlos.gastosquincena.ui.mes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.carlos.gastosquincena.data.entity.GastoPorCategoria
import com.carlos.gastosquincena.domain.Dinero
import com.carlos.gastosquincena.domain.Periodo
import com.carlos.gastosquincena.domain.ResumenPeriodo
import com.carlos.gastosquincena.ui.components.BarraProgreso
import com.carlos.gastosquincena.ui.components.DivisorFila
import com.carlos.gastosquincena.ui.components.EstadoVacio
import com.carlos.gastosquincena.ui.components.IconoCategoria
import com.carlos.gastosquincena.ui.components.MontoAnimado
import com.carlos.gastosquincena.ui.components.PantallaApp
import com.carlos.gastosquincena.ui.components.RaizApp
import com.carlos.gastosquincena.ui.components.SuperficiePlana
import com.carlos.gastosquincena.ui.components.SuperficieVidrio
import com.carlos.gastosquincena.ui.components.TextoDetalle
import com.carlos.gastosquincena.ui.components.TextoMonto
import com.carlos.gastosquincena.ui.components.VisualCategoria
import com.carlos.gastosquincena.ui.components.estaDesplazada
import com.carlos.gastosquincena.ui.components.rellenoLista
import com.carlos.gastosquincena.ui.components.visualDeCategoria
import com.carlos.gastosquincena.ui.theme.EstilosTexto
import com.carlos.gastosquincena.ui.theme.GastosTheme
import com.carlos.gastosquincena.ui.theme.LocalTokens
import kotlin.math.roundToInt

@Composable
fun ResumenMesScreen(vm: ResumenMesViewModel = viewModel(factory = ResumenMesViewModel.Factory)) {
    val estado by vm.uiState.collectAsStateWithLifecycle()
    ContenidoResumenMes(estado, vm::mesAnterior, vm::mesSiguiente, vm::irAlMesActual)
}

@Composable
private fun ContenidoResumenMes(
    estado: ResumenMesUiState,
    onAnterior: () -> Unit,
    onSiguiente: () -> Unit,
    onActual: () -> Unit
) {
    val lista = rememberLazyListState()
    PantallaApp(titulo = "Resumen del mes", conVidrio = lista.estaDesplazada()) { relleno ->
        LazyColumn(
            state = lista,
            modifier = Modifier.fillMaxSize(),
            contentPadding = rellenoLista(relleno),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { SelectorMes(estado, onAnterior, onSiguiente, onActual) }
            item { TarjetaMes(estado) }
            item { TituloSeccion("Gastos por categoría") }
            item { BloqueCategorias(estado) }
            // Con un solo pago al mes repetiría lo de arriba.
            if (estado.periodos.size > 1) {
                item { TituloSeccion("Por quincena") }
                item { BloquePeriodos(estado.periodos) }
            }
        }
    }
}

@Composable
private fun SelectorMes(
    estado: ResumenMesUiState,
    onAnterior: () -> Unit,
    onSiguiente: () -> Unit,
    onActual: () -> Unit
) {
    val t = LocalTokens.current
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onAnterior) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, "Mes anterior", tint = t.textoPrincipal)
        }
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(estado.titulo, style = EstilosTexto.cuerpo, color = t.textoPrincipal)
            TextoDetalle(estado.rango)
            if (!estado.esMesActual) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(percent = 50))
                        .clickable(role = Role.Button, onClick = onActual)
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Ir al actual", style = EstilosTexto.detalle, color = t.acento)
                }
            }
        }
        IconButton(onClick = onSiguiente) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, "Mes siguiente", tint = t.textoPrincipal)
        }
    }
}

@Composable
private fun TarjetaMes(estado: ResumenMesUiState) {
    val t = LocalTokens.current
    SuperficieVidrio(Modifier.fillMaxWidth()) {
        TextoDetalle("Gastos del mes")
        MontoAnimado(Dinero.formatear(estado.gastosCentavos), t.textoPrincipal, EstilosTexto.montoHero)
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                TextoDetalle("Ingresos")
                TextoMonto(Dinero.formatear(estado.ingresosCentavos), color = t.ingreso)
            }
            Column(Modifier.weight(1f)) {
                TextoDetalle("Balance")
                TextoMonto(
                    Dinero.formatear(estado.balanceCentavos),
                    color = if (estado.balanceCentavos < 0) t.gasto else t.textoPrincipal
                )
            }
        }
    }
}

@Composable
private fun TituloSeccion(texto: String) {
    Text(texto, style = EstilosTexto.tituloSeccion, color = LocalTokens.current.textoSecundario)
}

/**
 * Barras horizontales ordenadas de mayor a menor, en un solo color: comparan mejor que una dona y
 * cada fila lleva su nombre, monto y porcentaje, así que el color nunca es la única pista.
 */
@Composable
private fun BloqueCategorias(estado: ResumenMesUiState) {
    if (estado.categorias.isEmpty()) {
        if (!estado.cargando) EstadoVacio(Icons.Outlined.BarChart, "Sin gastos este mes")
        return
    }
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
        VisualCategoria(Icons.Outlined.Savings, t.acento)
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
                    color = t.acento,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(12.dp))
                TextoDetalle("$porcentaje %")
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
                    TextoMonto((if (ingresos > 0) "+" else "") + Dinero.formatear(ingresos), color = t.ingreso)
                    TextoMonto((if (gastos > 0) "-" else "") + Dinero.formatear(gastos), color = t.gasto)
                }
            }
        }
    }
}

// ---------- Previews ----------

private val estadoEjemplo = ResumenMesUiState(
    titulo = "Noviembre 2026",
    rango = "1 nov – 30 nov",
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
            ContenidoResumenMes(estadoEjemplo, {}, {}, {})
        }
    }
}
