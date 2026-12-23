package kinox.orbitcash.ui.obligacion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kinox.orbitcash.GastosApp
import kinox.orbitcash.data.GastosRepository
import kinox.orbitcash.data.entity.Categoria
import kinox.orbitcash.data.entity.Obligacion
import kinox.orbitcash.data.entity.TipoMovimiento
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ObligacionesUiState(
    val obligaciones: List<Obligacion> = emptyList(),
    val inactivas: List<Obligacion> = emptyList(),
    /** Cada pago fijo se muestra con el ícono de su categoría. */
    val categorias: Map<Long, Categoria> = emptyMap(),
    val cargando: Boolean = true
)

class ObligacionesViewModel(private val repo: GastosRepository) : ViewModel() {

    val uiState: StateFlow<ObligacionesUiState> =
        combine(
            repo.obligacionesActivas(), repo.obligacionesInactivas(), repo.categorias(TipoMovimiento.GASTO)
        ) { activas, inactivas, categorias ->
            ObligacionesUiState(activas, inactivas, categorias.associateBy { it.id }, cargando = false)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ObligacionesUiState())

    fun reactivar(obligacion: Obligacion) {
        viewModelScope.launch { repo.reactivarObligacion(obligacion.id) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                ObligacionesViewModel((this[APPLICATION_KEY] as GastosApp).repositorio)
            }
        }
    }
}
