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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class ObligacionesUiState(
    val obligaciones: List<Obligacion> = emptyList(),
    val cargando: Boolean = true
)

class ObligacionesViewModel(repo: GastosRepository) : ViewModel() {

    val uiState: StateFlow<ObligacionesUiState> = repo.obligacionesActivas()
        .map { ObligacionesUiState(it, cargando = false) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ObligacionesUiState())

    companion object {
        val Factory = viewModelFactory {
            initializer {
                ObligacionesViewModel((this[APPLICATION_KEY] as GastosApp).repositorio)
            }
        }
    }
}
