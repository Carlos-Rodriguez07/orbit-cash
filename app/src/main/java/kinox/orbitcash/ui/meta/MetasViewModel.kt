package kinox.orbitcash.ui.meta

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kinox.orbitcash.GastosApp
import kinox.orbitcash.data.GastosRepository
import kinox.orbitcash.data.entity.Meta
import kinox.orbitcash.data.entity.MetaConSaldo
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MetasUiState(
    val metas: List<MetaConSaldo> = emptyList(),
    val cargando: Boolean = true
) {
    val totalAhorradoCentavos: Long get() = metas.sumOf { it.saldoCentavos }
}

class MetasViewModel(private val repo: GastosRepository) : ViewModel() {

    val uiState: StateFlow<MetasUiState> = repo.metas()
        .map { MetasUiState(it, cargando = false) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MetasUiState())

    fun aportar(meta: Meta, centavos: Long, yaAhorrado: Boolean) {
        viewModelScope.launch { repo.aportarAMeta(meta, centavos, yaAhorrado) }
    }

    /** El diálogo ya valida contra el saldo; el repositorio vuelve a comprobarlo en la transacción. */
    fun retirar(meta: Meta, centavos: Long, alDisponible: Boolean, descripcion: String?) {
        viewModelScope.launch { repo.retirarDeMeta(meta, centavos, alDisponible, descripcion) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                MetasViewModel((this[APPLICATION_KEY] as GastosApp).repositorio)
            }
        }
    }
}
