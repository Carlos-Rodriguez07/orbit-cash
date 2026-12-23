package kinox.orbitcash.ui.deuda

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import java.time.LocalDate
import kinox.orbitcash.GastosApp
import kinox.orbitcash.data.GastosRepository
import kinox.orbitcash.data.entity.Deuda
import kinox.orbitcash.domain.OrigenPago
import kinox.orbitcash.domain.PagoPendiente
import kinox.orbitcash.domain.proximaFecha
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Una deuda activa con la fecha que le toca pagar; [vencida] si ya pasó y no se ha pagado. */
data class DeudaConPago(val deuda: Deuda, val proximoPago: LocalDate, val vencida: Boolean)

data class DeudasUiState(
    val deudas: List<DeudaConPago> = emptyList(),
    val inactivas: List<Deuda> = emptyList(),
    val cargando: Boolean = true
) {
    val totalCentavos: Long get() = deudas.sumOf { it.deuda.saldoCentavos }

    /** Lo último que se paga de una deuda puede ser menos que su mínimo. */
    val minimoAlMesCentavos: Long
        get() = deudas.sumOf { it.deuda.pagoMinimoCentavos.coerceAtMost(it.deuda.saldoCentavos) }
}

/** Lo pendiente de este periodo manda; si ya se pagó, toca la siguiente fecha. */
internal fun Deuda.conProximoPago(pagos: List<PagoPendiente>, hoy: LocalDate): DeudaConPago {
    val suyos = pagos.filter { it.origen == OrigenPago.DEUDA && it.refId == id }
    val pendiente = suyos.filterNot { it.pagado }.minOfOrNull { it.vence }
    val ultimoPagado = suyos.filter { it.pagado }.maxOfOrNull { it.vence }
    val fecha = pendiente ?: proximaFecha(diaPago, maxOf(hoy, ultimoPagado?.plusDays(1) ?: hoy))
    return DeudaConPago(this, fecha, vencida = fecha.isBefore(hoy))
}

@OptIn(ExperimentalCoroutinesApi::class)
class DeudasViewModel(private val repo: GastosRepository) : ViewModel() {

    private val pagosDelPeriodo = repo.calendario().flatMapLatest { cal ->
        repo.pagosDelPeriodo(cal.de(LocalDate.now()), cal)
    }

    val uiState: StateFlow<DeudasUiState> =
        combine(repo.deudasActivas(), repo.deudasInactivas(), pagosDelPeriodo) { activas, inactivas, pagos ->
            val hoy = LocalDate.now()
            DeudasUiState(activas.map { it.conProximoPago(pagos, hoy) }, inactivas, cargando = false)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DeudasUiState())

    fun reactivar(deuda: Deuda) {
        viewModelScope.launch { repo.reactivarDeuda(deuda.id) }
    }

    fun reactivarConSaldo(deuda: Deuda, saldoCentavos: Long) {
        viewModelScope.launch { repo.reactivarDeudaConSaldo(deuda.id, saldoCentavos) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                DeudasViewModel((this[APPLICATION_KEY] as GastosApp).repositorio)
            }
        }
    }
}
