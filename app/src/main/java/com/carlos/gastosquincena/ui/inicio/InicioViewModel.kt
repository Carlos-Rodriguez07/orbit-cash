package com.carlos.gastosquincena.ui.inicio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.carlos.gastosquincena.GastosApp
import com.carlos.gastosquincena.data.GastosRepository
import com.carlos.gastosquincena.data.entity.MovimientoConCategoria
import com.carlos.gastosquincena.domain.PagoPendiente
import com.carlos.gastosquincena.domain.Quincena
import com.carlos.gastosquincena.domain.ResumenQuincena
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InicioUiState(
    val quincena: Quincena = Quincena.actual(),
    val resumen: ResumenQuincena = ResumenQuincena(0, 0),
    val pagos: List<PagoPendiente> = emptyList(),
    val movimientos: List<MovimientoConCategoria> = emptyList(),
    val cargando: Boolean = true
) {
    /** Lo que falta pagar de obligaciones y deudas en esta quincena. */
    val pendienteCentavos: Long get() = pagos.filterNot { it.pagado }.sumOf { it.montoCentavos }

    /** Balance después de cubrir los pagos pendientes. */
    val disponibleCentavos: Long get() = resumen.balanceCentavos - pendienteCentavos

    /** Porción gastada del ingreso, solo para la barra: mayor que 1 si se gastó de más. */
    val fraccionGastada: Float get() = when {
        resumen.ingresosCentavos > 0 -> resumen.gastosCentavos.toFloat() / resumen.ingresosCentavos
        resumen.gastosCentavos > 0 -> Float.MAX_VALUE
        else -> 0f
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class InicioViewModel(private val repo: GastosRepository) : ViewModel() {

    private val quincena = MutableStateFlow(Quincena.actual())

    val uiState: StateFlow<InicioUiState> = quincena
        .flatMapLatest { q ->
            combine(
                repo.resumen(q),
                repo.pagosDeQuincena(q),
                repo.movimientos(q)
            ) { resumen, pagos, movimientos ->
                InicioUiState(q, resumen, pagos, movimientos, cargando = false)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InicioUiState())

    fun quincenaAnterior() = quincena.update { it.anterior() }
    fun quincenaSiguiente() = quincena.update { it.siguiente() }
    fun irAQuincenaActual() = quincena.update { Quincena.actual() }

    fun pagar(pago: PagoPendiente) {
        viewModelScope.launch { repo.registrarPago(pago) }
    }

    private val _aviso = MutableStateFlow<String?>(null)

    /** Mensaje cuando una acción no se pudo hacer. */
    val aviso: StateFlow<String?> = _aviso.asStateFlow()

    fun eliminar(item: MovimientoConCategoria) {
        viewModelScope.launch {
            if (!repo.eliminarMovimiento(item.movimiento)) {
                _aviso.value = "Ya retiraste parte de ese dinero de la meta. " +
                    "Elimina primero el retiro para poder quitar este aporte."
            }
        }
    }

    fun cerrarAviso() {
        _aviso.value = null
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                InicioViewModel((this[APPLICATION_KEY] as GastosApp).repositorio)
            }
        }
    }
}
