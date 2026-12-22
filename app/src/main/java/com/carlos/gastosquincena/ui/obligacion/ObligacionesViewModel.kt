package com.carlos.gastosquincena.ui.obligacion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.carlos.gastosquincena.GastosApp
import com.carlos.gastosquincena.data.GastosRepository
import com.carlos.gastosquincena.data.entity.Obligacion
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ObligacionesUiState(
    val obligaciones: List<Obligacion> = emptyList(),
    val inactivas: List<Obligacion> = emptyList(),
    val cargando: Boolean = true
)

class ObligacionesViewModel(private val repo: GastosRepository) : ViewModel() {

    val uiState: StateFlow<ObligacionesUiState> =
        combine(repo.obligacionesActivas(), repo.obligacionesInactivas()) { activas, inactivas ->
            ObligacionesUiState(activas, inactivas, cargando = false)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ObligacionesUiState())

    fun archivar(obligacion: Obligacion) {
        viewModelScope.launch { repo.archivarObligacion(obligacion.id) }
    }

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
