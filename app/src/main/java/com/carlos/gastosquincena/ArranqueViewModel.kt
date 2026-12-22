package com.carlos.gastosquincena

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.carlos.gastosquincena.data.GastosRepository
import com.carlos.gastosquincena.data.PreferenciasRepository
import com.carlos.gastosquincena.domain.Pista
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Decide si la app abre en la bienvenida o en Inicio. */
class ArranqueViewModel(
    private val ajustes: PreferenciasRepository,
    private val repo: GastosRepository
) : ViewModel() {

    private val _esPrimerUso = MutableStateFlow<Boolean?>(null)

    /** null mientras se averigua: la pantalla de apertura sigue a la vista. */
    val esPrimerUso: StateFlow<Boolean?> = _esPrimerUso.asStateFlow()

    val cifrasOcultas: StateFlow<Boolean> = ajustes.preferencias
        .map { it.cifrasOcultas }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _registrarGasto = MutableStateFlow(false)

    /** Se abrió desde el atajo: hay que ir directo al registro. Espera si falta la bienvenida. */
    val registrarGasto: StateFlow<Boolean> = _registrarGasto.asStateFlow()

    fun pedirRegistro() {
        _registrarGasto.value = true
    }

    fun registroAbierto() {
        _registrarGasto.value = false
    }

    init {
        viewModelScope.launch {
            val completado = ajustes.preferencias.first().onboardingCompletado
            // Quien ya usaba la app o restauró una copia tiene datos: no necesita la bienvenida.
            if (!completado && repo.hayDatos()) {
                ajustes.marcarPistaVista(Pista.PRIMER_GASTO)
                ajustes.guardarOnboardingCompletado(true)
                _esPrimerUso.value = false
            } else {
                _esPrimerUso.value = !completado
            }
        }
    }

    fun terminarBienvenida() {
        viewModelScope.launch {
            ajustes.guardarOnboardingCompletado(true)
            _esPrimerUso.value = false
        }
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
