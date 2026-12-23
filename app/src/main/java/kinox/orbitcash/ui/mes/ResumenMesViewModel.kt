package kinox.orbitcash.ui.mes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kinox.orbitcash.GastosApp
import kinox.orbitcash.data.GastosRepository
import kinox.orbitcash.data.entity.GastoPorCategoria
import kinox.orbitcash.domain.Periodo
import kinox.orbitcash.domain.ResumenPeriodo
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

/** Un periodo del mes con sus fechas reales y totales. */
data class PeriodoDelMes(val periodo: Periodo, val rango: String, val resumen: ResumenPeriodo)

data class ResumenMesUiState(
    val mes: YearMonth = YearMonth.now(),
    val titulo: String = "",
    val rango: String = "",
    /** En minúscula, para dentro de una frase. */
    val nombreMes: String = "",
    val esMesActual: Boolean = true,
    val periodos: List<PeriodoDelMes> = emptyList(),
    val categorias: List<GastoPorCategoria> = emptyList(),
    val cargando: Boolean = true
) {
    val ingresosCentavos: Long get() = periodos.sumOf { it.resumen.ingresosCentavos }
    val gastosCentavos: Long get() = periodos.sumOf { it.resumen.gastosCentavos }
    val balanceCentavos: Long get() = ingresosCentavos - gastosCentavos
}

private val formatoMes = DateTimeFormatter.ofPattern("MMMM yyyy", Locale("es"))
private val formatoNombreMes = DateTimeFormatter.ofPattern("MMMM", Locale("es"))
private val formatoMesCorto = DateTimeFormatter.ofPattern("MMM", Locale("es"))

/** Ej.: "29 ene" (sin el punto que agregan algunos formatos en español). */
private fun diaMes(fecha: LocalDate) = "${fecha.dayOfMonth} ${fecha.format(formatoMesCorto).trimEnd('.')}"

/** El mes abarca sus periodos con las fechas reales (contando pagos adelantados). */
@OptIn(ExperimentalCoroutinesApi::class)
class ResumenMesViewModel(private val repo: GastosRepository) : ViewModel() {

    /** null = el mes del periodo actual. */
    private val seleccion = MutableStateFlow<YearMonth?>(null)

    val uiState: StateFlow<ResumenMesUiState> = combine(repo.calendario(), seleccion, ::Pair)
        .flatMapLatest { (cal, elegido) ->
            val actual = cal.de(LocalDate.now()).yearMonth
            val mes = elegido ?: actual
            val periodos = Periodo.delMes(mes, cal.tipo)
            val desde = cal.inicio(periodos.first())
            val hasta = cal.fin(periodos.last())
            combine(
                combine(periodos.map { repo.resumen(it, cal) }) { it.toList() },
                repo.gastosPorCategoria(desde, hasta)
            ) { resumenes, categorias ->
                ResumenMesUiState(
                    mes = mes,
                    titulo = mes.format(formatoMes).replaceFirstChar { it.uppercase() },
                    rango = if (YearMonth.from(desde) == YearMonth.from(hasta)) {
                        "${desde.dayOfMonth}–${diaMes(hasta)}"
                    } else {
                        "${diaMes(desde)} – ${diaMes(hasta)}"
                    },
                    nombreMes = mes.format(formatoNombreMes),
                    esMesActual = mes == actual,
                    periodos = periodos.zip(resumenes) { p, resumen -> PeriodoDelMes(p, cal.rango(p), resumen) },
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
