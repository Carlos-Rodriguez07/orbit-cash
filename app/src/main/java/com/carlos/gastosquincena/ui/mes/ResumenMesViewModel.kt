package com.carlos.gastosquincena.ui.mes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.carlos.gastosquincena.GastosApp
import com.carlos.gastosquincena.data.GastosRepository
import com.carlos.gastosquincena.data.entity.GastoPorCategoria
import com.carlos.gastosquincena.domain.Quincena
import com.carlos.gastosquincena.domain.ResumenQuincena
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Una quincena del mes con sus fechas reales y totales. */
data class QuincenaDelMes(val quincena: Quincena, val rango: String, val resumen: ResumenQuincena)

data class ResumenMesUiState(
    val mes: YearMonth = YearMonth.now(),
    val titulo: String = "",
    val rango: String = "",
    val esMesActual: Boolean = true,
    val quincenas: List<QuincenaDelMes> = emptyList(),
    val categorias: List<GastoPorCategoria> = emptyList(),
    val cargando: Boolean = true
) {
    val ingresosCentavos: Long get() = quincenas.sumOf { it.resumen.ingresosCentavos }
    val gastosCentavos: Long get() = quincenas.sumOf { it.resumen.gastosCentavos }
    val balanceCentavos: Long get() = ingresosCentavos - gastosCentavos
}

private val formatoMes = DateTimeFormatter.ofPattern("MMMM yyyy", Locale("es"))
private val formatoMesCorto = DateTimeFormatter.ofPattern("MMM", Locale("es"))

/** Ej.: "29 ene" (sin el punto que agregan algunos formatos en español). */
private fun diaMes(fecha: LocalDate) = "${fecha.dayOfMonth} ${fecha.format(formatoMesCorto).trimEnd('.')}"

/** El mes abarca sus dos quincenas con las fechas reales (contando pagos adelantados). */
@OptIn(ExperimentalCoroutinesApi::class)
class ResumenMesViewModel(private val repo: GastosRepository) : ViewModel() {

    /** null = el mes de la quincena actual. */
    private val seleccion = MutableStateFlow<YearMonth?>(null)

    val uiState: StateFlow<ResumenMesUiState> = combine(repo.calendario(), seleccion, ::Pair)
        .flatMapLatest { (cal, elegido) ->
            val actual = cal.de(LocalDate.now()).yearMonth
            val mes = elegido ?: actual
            val primera = Quincena(mes.year, mes.monthValue, 1)
            val segunda = Quincena(mes.year, mes.monthValue, 2)
            val desde = cal.inicio(primera)
            val hasta = cal.fin(segunda)
            combine(
                repo.resumen(primera, cal),
                repo.resumen(segunda, cal),
                repo.gastosPorCategoria(desde, hasta)
            ) { r1, r2, categorias ->
                ResumenMesUiState(
                    mes = mes,
                    titulo = mes.format(formatoMes).replaceFirstChar { it.uppercase() },
                    rango = "${diaMes(desde)} – ${diaMes(hasta)}",
                    esMesActual = mes == actual,
                    quincenas = listOf(
                        QuincenaDelMes(primera, cal.rango(primera), r1),
                        QuincenaDelMes(segunda, cal.rango(segunda), r2)
                    ),
                    categorias = categorias,
                    cargando = false
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ResumenMesUiState())

    fun mesAnterior() = seleccion.update { uiState.value.mes.minusMonths(1) }
    fun mesSiguiente() = seleccion.update { uiState.value.mes.plusMonths(1) }
    fun irAlMesActual() = seleccion.update { null }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                ResumenMesViewModel((this[APPLICATION_KEY] as GastosApp).repositorio)
            }
        }
    }
}
