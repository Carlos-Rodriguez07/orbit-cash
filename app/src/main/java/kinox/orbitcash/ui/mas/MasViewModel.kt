package kinox.orbitcash.ui.mas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kinox.orbitcash.GastosApp
import kinox.orbitcash.data.Preferencias
import kinox.orbitcash.data.PreferenciasRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MasViewModel(private val ajustes: PreferenciasRepository) : ViewModel() {

    /** null mientras se leen. */
    val preferencias: StateFlow<Preferencias?> = ajustes.preferencias
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun repetirAyudas() {
        viewModelScope.launch { ajustes.repetirAyudas() }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                MasViewModel((this[APPLICATION_KEY] as GastosApp).preferencias)
            }
        }
    }
}
