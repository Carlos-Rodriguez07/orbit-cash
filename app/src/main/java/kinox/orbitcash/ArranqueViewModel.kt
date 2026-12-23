package kinox.orbitcash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kinox.orbitcash.data.GastosRepository
import kinox.orbitcash.data.PreferenciasRepository
import kinox.orbitcash.domain.Guia
import kinox.orbitcash.domain.Pista
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Lo que la app necesita saber al abrir, antes de mostrar Inicio. */
class ArranqueViewModel(
    private val ajustes: PreferenciasRepository,
    private val repo: GastosRepository
) : ViewModel() {

    /** null mientras se averigua: la pantalla de apertura sigue a la vista. */
    val guiasVistas: StateFlow<Set<Guia>?> = ajustes.preferencias
        .map { it.guiasVistas }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val cifrasOcultas: StateFlow<Boolean> = ajustes.preferencias
        .map { it.cifrasOcultas }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _registrarGasto = MutableStateFlow(false)

    /** Se abrió desde el atajo: hay que ir directo al registro. */
    val registrarGasto: StateFlow<Boolean> = _registrarGasto.asStateFlow()

    fun pedirRegistro() {
        _registrarGasto.value = true
    }

    fun registroAbierto() {
        _registrarGasto.value = false
    }

    init {
        viewModelScope.launch {
            // Quien ya usaba la app o restauró una copia no necesita que le celebren el primer gasto.
            if (repo.hayDatos()) ajustes.marcarPistaVista(Pista.PRIMER_GASTO)
        }
    }

    fun guiaTerminada(guia: Guia) {
        viewModelScope.launch { ajustes.marcarGuiaVista(guia) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as GastosApp
                ArranqueViewModel(app.preferencias, app.repositorio)
            }
        }
    }
}
