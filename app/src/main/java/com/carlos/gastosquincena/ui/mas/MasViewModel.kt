package com.carlos.gastosquincena.ui.mas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.carlos.gastosquincena.GastosApp
import com.carlos.gastosquincena.data.Preferencias
import com.carlos.gastosquincena.data.PreferenciasRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class MasViewModel(ajustes: PreferenciasRepository) : ViewModel() {

    /** null mientras se leen. */
    val preferencias: StateFlow<Preferencias?> = ajustes.preferencias
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    companion object {
        val Factory = viewModelFactory {
            initializer {
                MasViewModel((this[APPLICATION_KEY] as GastosApp).preferencias)
            }
        }
    }
}
