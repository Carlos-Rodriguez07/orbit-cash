package com.carlos.gastosquincena

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.carlos.gastosquincena.data.PreferenciasRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Decide si la app abre en la bienvenida o en Inicio. */
class ArranqueViewModel(private val ajustes: PreferenciasRepository) : ViewModel() {

    /** null mientras se leen los ajustes: la pantalla de apertura sigue a la vista. */
    val esPrimerUso: StateFlow<Boolean?> = ajustes.preferencias
        .map { !it.onboardingCompletado }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun terminarBienvenida() {
        viewModelScope.launch { ajustes.guardarOnboardingCompletado(true) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                ArranqueViewModel((this[APPLICATION_KEY] as GastosApp).preferencias)
            }
        }
    }
}
