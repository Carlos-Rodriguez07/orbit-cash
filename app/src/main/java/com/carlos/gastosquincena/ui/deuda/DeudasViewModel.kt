package com.carlos.gastosquincena.ui.deuda

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.carlos.gastosquincena.GastosApp
import com.carlos.gastosquincena.data.GastosRepository
import com.carlos.gastosquincena.data.entity.Deuda
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DeudasUiState(
    val deudas: List<Deuda> = emptyList(),
    val inactivas: List<Deuda> = emptyList(),
    val cargando: Boolean = true
)

class DeudasViewModel(private val repo: GastosRepository) : ViewModel() {

    val uiState: StateFlow<DeudasUiState> =
        combine(repo.deudasActivas(), repo.deudasInactivas()) { activas, inactivas ->
            DeudasUiState(activas, inactivas, cargando = false)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DeudasUiState())

    fun archivar(deuda: Deuda) {
        viewModelScope.launch { repo.archivarDeuda(deuda.id) }
    }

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
