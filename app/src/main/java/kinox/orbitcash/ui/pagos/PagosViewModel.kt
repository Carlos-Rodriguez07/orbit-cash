package kinox.orbitcash.ui.pagos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import java.time.LocalDate
import kinox.orbitcash.GastosApp
import kinox.orbitcash.avisos.AvisosDePago
import kinox.orbitcash.data.GastosRepository
import kinox.orbitcash.data.entity.Categoria
import kinox.orbitcash.data.entity.Deuda
import kinox.orbitcash.data.entity.Obligacion
import kinox.orbitcash.data.entity.TipoMovimiento
import kinox.orbitcash.domain.DeudaEnCuotas
import kinox.orbitcash.domain.PagoPendiente
import kinox.orbitcash.domain.proximoPago
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Un pago fijo con la próxima fecha que le toca. */
data class FijoConFecha(val obligacion: Obligacion, val vence: LocalDate)

data class PagosUiState(
    /** Las que todavía tienen cuotas por pagar. */
    val cuotas: List<DeudaEnCuotas> = emptyList(),
    /** Terminadas de pagar u ocultas por el usuario. */
    val cuotasInactivas: List<DeudaEnCuotas> = emptyList(),
    val fijos: List<FijoConFecha> = emptyList(),
    val fijosInactivos: List<Obligacion> = emptyList(),
    /** Cada pago fijo se muestra con el ícono de su categoría. */
    val categorias: Map<Long, Categoria> = emptyMap(),
    val dineroCentavos: Long = 0,
    val cargando: Boolean = true
) {
    val cuotasAlMesCentavos: Long get() = cuotas.sumOf { it.deuda.cuotaCentavos }
    val fijosAlMesCentavos: Long get() = fijos.sumOf { it.obligacion.montoCentavos }
}

class PagosViewModel(private val repo: GastosRepository, private val avisos: AvisosDePago) : ViewModel() {

    private val deudas = combine(repo.deudasActivas(), repo.deudasInactivas(), repo.pagosHechos()) { activas, ocultas, hechos ->
        fun Deuda.conPagos() = DeudaEnCuotas(this, hechos.filter { it.deudaId == id })
        val (terminadas, enCurso) = activas.map { it.conPagos() }.partition { it.terminada }
        enCurso.sortedBy { it.proxima?.vence } to terminadas + ocultas.map { it.conPagos() }
    }

    private val fijos = combine(repo.obligacionesActivas(), repo.pagosHechos()) { activas, hechos ->
        val hoy = LocalDate.now()
        activas.map { o -> FijoConFecha(o, o.proximoPago(hechos.filter { it.obligacionId == o.id }, hoy).vence) }
            .sortedBy { it.vence }
    }

    val uiState: StateFlow<PagosUiState> = combine(
        deudas, fijos, repo.obligacionesInactivas(), repo.categorias(TipoMovimiento.GASTO), repo.dineroDiario()
    ) { (enCurso, inactivas), fijos, fijosInactivos, categorias, dinero ->
        PagosUiState(
            enCurso, inactivas, fijos, fijosInactivos, categorias.associateBy { it.id }, dinero, cargando = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PagosUiState())

    fun pagar(pago: PagoPendiente) {
        viewModelScope.launch {
            repo.registrarPago(pago)
            avisos.quitar(pago)
        }
    }

    fun reactivar(deuda: Deuda) {
        viewModelScope.launch { repo.reactivarDeuda(deuda.id) }
    }

    fun reactivar(obligacion: Obligacion) {
        viewModelScope.launch { repo.reactivarObligacion(obligacion.id) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as GastosApp
                PagosViewModel(app.repositorio, app.avisos)
            }
        }
    }
}
