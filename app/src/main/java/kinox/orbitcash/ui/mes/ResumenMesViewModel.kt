package kinox.orbitcash.ui.mes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kinox.orbitcash.GastosApp
import kinox.orbitcash.data.GastosRepository
import kinox.orbitcash.data.entity.GastoPorCategoria
import kinox.orbitcash.domain.Totales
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

data class ResumenMesUiState(
    val mes: YearMonth = YearMonth.now(),
    val titulo: String = "",
    val rango: String = "",
    /** En minúscula, para dentro de una frase. */
    val nombreMes: String = "",
    val esMesActual: Boolean = true,
    val totales: Totales = Totales(0, 0),
    val categorias: List<GastoPorCategoria> = emptyList(),
    val cargando: Boolean = true
) {
    val ingresosCentavos: Long get() = totales.ingresosCentavos
    val gastosCentavos: Long get() = totales.gastosCentavos
    val balanceCentavos: Long get() = totales.balanceCentavos
}

private val formatoMes = DateTimeFormatter.ofPattern("MMMM yyyy", Locale("es"))
private val formatoNombreMes = DateTimeFormatter.ofPattern("MMMM", Locale("es"))
private val formatoMesCorto = DateTimeFormatter.ofPattern("MMM", Locale("es"))

/** Ej.: "29 ene" (sin el punto que agregan algunos formatos en español). */
private fun diaMes(fecha: LocalDate) = "${fecha.dayOfMonth} ${fecha.format(formatoMesCorto).trimEnd('.')}"

/** Un reporte de lo que entró y salió en cada mes; no cambia el dinero de Inicio. */
@OptIn(ExperimentalCoroutinesApi::class)
class ResumenMesViewModel(private val repo: GastosRepository) : ViewModel() {

    /** null = el mes actual. */
    private val seleccion = MutableStateFlow<YearMonth?>(null)

    val uiState: StateFlow<ResumenMesUiState> = seleccion
        .flatMapLatest { elegido ->
            val actual = YearMonth.now()
            val mes = elegido ?: actual
            val desde = mes.atDay(1)
            val hasta = mes.atEndOfMonth()
            combine(repo.totales(desde, hasta), repo.gastosPorCategoria(desde, hasta)) { totales, categorias ->
                ResumenMesUiState(
                    mes = mes,
                    titulo = mes.format(formatoMes).replaceFirstChar { it.uppercase() },
                    rango = "1–${diaMes(hasta)}",
                    nombreMes = mes.format(formatoNombreMes),
                    esMesActual = mes == actual,
                    totales = totales,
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
