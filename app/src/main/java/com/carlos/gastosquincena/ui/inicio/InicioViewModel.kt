package com.carlos.gastosquincena.ui.inicio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.carlos.gastosquincena.GastosApp
import com.carlos.gastosquincena.avisos.AvisosDePago
import com.carlos.gastosquincena.data.GastosRepository
import com.carlos.gastosquincena.data.PreferenciasRepository
import com.carlos.gastosquincena.data.entity.Movimiento
import com.carlos.gastosquincena.data.entity.MovimientoConCategoria
import com.carlos.gastosquincena.data.entity.TipoMovimiento
import com.carlos.gastosquincena.domain.CalendarioPeriodos
import com.carlos.gastosquincena.domain.PagoPendiente
import com.carlos.gastosquincena.domain.Periodo
import com.carlos.gastosquincena.domain.Pista
import com.carlos.gastosquincena.domain.ResumenPeriodo
import com.carlos.gastosquincena.domain.pistaPara
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Mensaje cuando una acción no se pudo hacer. */
data class Aviso(val titulo: String, val mensaje: String)

data class InicioUiState(
    val periodo: Periodo = Periodo.actual(),
    /** Fechas reales, ej. "13–30 nov" si se adelantó. */
    val rango: String = "",
    val esActual: Boolean = true,
    /** Es la quincena siguiente y todavía no empieza: se puede iniciar hoy si ya llegó el pago. */
    val puedeIniciarHoy: Boolean = false,
    val adelantoManual: Boolean = false,
    val resumen: ResumenPeriodo = ResumenPeriodo(0, 0),
    val pagos: List<PagoPendiente> = emptyList(),
    val movimientos: List<MovimientoConCategoria> = emptyList(),
    val cargando: Boolean = true
) {
    /** Lo que falta pagar de obligaciones y deudas en esta quincena. */
    val pendienteCentavos: Long get() = pagos.filterNot { it.pagado }.sumOf { it.montoCentavos }

    /** Lo que de verdad se puede gastar: ingresos menos gastos y menos lo que falta por pagar. */
    val teQuedanCentavos: Long get() = resumen.balanceCentavos - pendienteCentavos

    /** Porción del ingreso ya gastada o por pagar, solo para la barra: mayor que 1 si no alcanza. */
    val fraccionUsada: Float
        get() {
            val usado = resumen.gastosCentavos + pendienteCentavos
            return when {
                resumen.ingresosCentavos > 0 -> usado.toFloat() / resumen.ingresosCentavos
                usado > 0 -> Float.MAX_VALUE
                else -> 0f
            }
        }
}

@OptIn(ExperimentalCoroutinesApi::class)
class InicioViewModel(
    private val repo: GastosRepository,
    private val avisos: AvisosDePago,
    private val ajustes: PreferenciasRepository
) : ViewModel() {

    /** Quincena elegida con las flechas; null = la actual según el calendario (con adelantos). */
    private val seleccion = MutableStateFlow<Periodo?>(null)

    val uiState: StateFlow<InicioUiState> = combine(repo.calendario(), seleccion, ::Pair)
        .flatMapLatest { (cal, elegida) ->
            val hoy = LocalDate.now()
            val actual = cal.de(hoy)
            // Si se cambió el tipo de periodo, el elegido antes ya no existe.
            val q = elegida?.takeIf { it.tipo == cal.tipo } ?: actual
            combine(
                repo.resumen(q, cal),
                repo.pagosDelPeriodo(q, cal),
                repo.movimientos(q, cal)
            ) { resumen, pagos, movimientos ->
                InicioUiState(
                    periodo = q,
                    rango = cal.rango(q),
                    esActual = q == actual,
                    // Solo la quincena siguiente, en los días previos al pago y sin dejar vacía la actual.
                    puedeIniciarHoy = q == actual.siguiente() &&
                        hoy.isBefore(cal.inicio(q)) &&
                        hoy.isAfter(cal.inicio(actual)) &&
                        CalendarioPeriodos.adelantoPermitido(q, hoy),
                    adelantoManual = cal.tieneAdelantoManual(q),
                    resumen = resumen,
                    pagos = pagos,
                    movimientos = movimientos,
                    cargando = false
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InicioUiState())

    val pista: StateFlow<Pista?> = combine(uiState, ajustes.preferencias) { estado, preferencias ->
        val hoy = LocalDate.now()
        pistaPara(
            // Un gasto anotado a mano, no un pago ni un aporte a una meta.
            hayGastos = estado.movimientos.any {
                val m = it.movimiento
                m.tipo == TipoMovimiento.GASTO && m.deudaId == null && m.obligacionId == null && m.metaId == null
            },
            hayPagosPorHacer = estado.pagos.any { !it.pagado && it.sePuedePagar(hoy) },
            vistas = preferencias.pistasVistas
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun cerrarPista(pista: Pista) {
        viewModelScope.launch { ajustes.marcarPistaVista(pista) }
    }

    fun alternarCifras() {
        viewModelScope.launch { ajustes.alternarCifras() }
    }

    fun periodoAnterior() = seleccion.update { uiState.value.periodo.anterior() }
    fun periodoSiguiente() = seleccion.update { uiState.value.periodo.siguiente() }
    fun irAlPeriodoActual() = seleccion.update { null }

    /** La quincena que se está viendo empieza hoy; sigue seleccionada para ver el cambio. */
    fun iniciarHoy() {
        val q = uiState.value.periodo
        seleccion.value = q
        viewModelScope.launch { repo.adelantarPeriodo(q, LocalDate.now()) }
    }

    fun deshacerAdelanto() {
        val q = uiState.value.periodo
        seleccion.value = q
        viewModelScope.launch { repo.quitarAdelanto(q) }
    }

    fun pagar(pago: PagoPendiente) {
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
    fun eliminar(item: MovimientoConCategoria, milisParaDeshacer: Long) {
        viewModelScope.launch {
            if (repo.eliminarMovimiento(item.movimiento)) {
                cierreBorrado?.cancel()
                _borrado.value = item.movimiento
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
