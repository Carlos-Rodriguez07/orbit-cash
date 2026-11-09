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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class DeudasUiState(
    val deudas: List<Deuda> = emptyList(),
    val cargando: Boolean = true
)

class DeudasViewModel(repo: GastosRepository) : ViewModel() {

    val uiState: StateFlow<DeudasUiState> = repo.deudasActivas()
        .map { DeudasUiState(it, cargando = false) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DeudasUiState())

    companion object {
        val Factory = viewModelFactory {
            initializer {
                DeudasViewModel((this[APPLICATION_KEY] as GastosApp).repositorio)
            }
        }
    }
}
