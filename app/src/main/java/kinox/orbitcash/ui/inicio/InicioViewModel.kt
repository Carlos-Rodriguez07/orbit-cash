package kinox.orbitcash.ui.inicio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kinox.orbitcash.GastosApp
import kinox.orbitcash.avisos.AvisosDePago
import kinox.orbitcash.data.GastosRepository
import kinox.orbitcash.data.PreferenciasRepository
import kinox.orbitcash.data.entity.Movimiento
import kinox.orbitcash.data.entity.MovimientoConCategoria
import kinox.orbitcash.data.entity.TipoMovimiento
import kinox.orbitcash.domain.PagoPendiente
import kinox.orbitcash.domain.Pista
import kinox.orbitcash.domain.pistaPara
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Mensaje cuando una acción no se pudo hacer. */
data class Aviso(val titulo: String, val mensaje: String)

data class InicioUiState(
    /** El dinero de uso diario, tal cual: baja solo cuando se paga o se gasta. */
    val dineroCentavos: Long = 0,
    val pagos: List<PagoPendiente> = emptyList(),
    val movimientos: List<MovimientoConCategoria> = emptyList(),
    val cargando: Boolean = true
) {
    val pendienteCentavos: Long get() = pagos.filterNot { it.pagado }.sumOf { it.montoCentavos }

    /** Lo que falta para poder pagar todo lo pendiente; 0 si alcanza. */
    val noAlcanzaCentavos: Long get() = (pendienteCentavos - dineroCentavos).coerceAtLeast(0)

    /** Nada registrado ni por pagar: se muestran los primeros pasos. */
    val estaVacio: Boolean get() = !cargando && pagos.isEmpty() && movimientos.isEmpty()
}

class InicioViewModel(
    private val repo: GastosRepository,
    private val avisos: AvisosDePago,
    private val ajustes: PreferenciasRepository
) : ViewModel() {

    val uiState: StateFlow<InicioUiState> =
        combine(repo.dineroDiario(), repo.pagos(), repo.movimientos()) { dinero, pagos, movimientos ->
            InicioUiState(dinero, pagos, movimientos, cargando = false)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InicioUiState())

    val pista: StateFlow<Pista?> = combine(uiState, ajustes.preferencias) { estado, preferencias ->
        pistaPara(
            // Un gasto anotado a mano, no un pago ni un aporte a una meta.
            hayGastos = estado.movimientos.any {
                val m = it.movimiento
                m.tipo == TipoMovimiento.GASTO && m.deudaId == null && m.obligacionId == null && m.metaId == null
            },
            hayPagosPorHacer = estado.pagos.any { !it.pagado },
            vistas = preferencias.pistasVistas
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun cerrarPista(pista: Pista) {
        viewModelScope.launch { ajustes.marcarPistaVista(pista) }
    }

    fun alternarCifras() {
        viewModelScope.launch { ajustes.alternarCifras() }
    }

    private val _sinDinero = MutableStateFlow<PagoPendiente?>(null)

    /** El pago que se quiso hacer sin tener lo suficiente: se pregunta antes de registrarlo. */
    val sinDinero: StateFlow<PagoPendiente?> = _sinDinero.asStateFlow()

    fun olvidarPago() {
        _sinDinero.value = null
    }

    fun pagar(pago: PagoPendiente) {
        if (pago.montoCentavos > uiState.value.dineroCentavos) _sinDinero.value = pago else pagarDeTodasFormas(pago)
    }

    fun pagarDeTodasFormas(pago: PagoPendiente) {
        olvidarPago()
        // Deshacer después de volver a pagar dejaría el pago duplicado.
        olvidarBorrado()
        viewModelScope.launch {
            repo.registrarPago(pago)
            avisos.quitar(pago)
        }
    }

    fun quitarPago(pago: PagoPendiente) {
        viewModelScope.launch { repo.quitarPago(pago) }
    }

    private val _aviso = MutableStateFlow<Aviso?>(null)
    val aviso: StateFlow<Aviso?> = _aviso.asStateFlow()

    private val _borrado = MutableStateFlow<Movimiento?>(null)

    /** Último movimiento borrado, mientras todavía se puede deshacer. */
    val borrado: StateFlow<Movimiento?> = _borrado.asStateFlow()
    private var cierreBorrado: Job? = null

    /** Borra al instante y permite deshacerlo durante [milisParaDeshacer]. */
    fun eliminar(movimiento: Movimiento, milisParaDeshacer: Long) {
        viewModelScope.launch {
            if (repo.eliminarMovimiento(movimiento)) {
                cierreBorrado?.cancel()
                _borrado.value = movimiento
                cierreBorrado = launch {
                    delay(milisParaDeshacer)
                    _borrado.value = null
                }
            } else {
                _aviso.value = Aviso(
                    "No se pudo eliminar",
                    "Ya retiraste parte de ese dinero de la meta. " +
                        "Elimina primero el retiro para poder quitar este aporte."
                )
            }
        }
    }

    fun eliminar(id: Long, milisParaDeshacer: Long) {
        viewModelScope.launch { repo.obtenerMovimiento(id)?.let { eliminar(it, milisParaDeshacer) } }
    }

    fun deshacerBorrado() {
        val movimiento = _borrado.value ?: return
        olvidarBorrado()
        viewModelScope.launch {
            if (!repo.restaurarMovimiento(movimiento)) {
                _aviso.value = Aviso(
                    "No se pudo deshacer",
                    "La meta cambió y ya no se puede recuperar lo que borraste."
                )
            }
        }
    }

    private fun olvidarBorrado() {
        cierreBorrado?.cancel()
        _borrado.value = null
    }

    fun cerrarAviso() {
        _aviso.value = null
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as GastosApp
                InicioViewModel(app.repositorio, app.avisos, app.preferencias)
            }
        }
    }
}
