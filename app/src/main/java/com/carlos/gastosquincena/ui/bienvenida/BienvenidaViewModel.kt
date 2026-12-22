package com.carlos.gastosquincena.ui.bienvenida

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.carlos.gastosquincena.GastosApp
import com.carlos.gastosquincena.ui.mas.PeriodoForm
import com.carlos.gastosquincena.ui.mas.aFormulario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class Paso { PORTADA, PERIODO }

data class BienvenidaUiState(
    val paso: Paso = Paso.PORTADA,
    val periodo: PeriodoForm = PeriodoForm(),
    val guardando: Boolean = false,
    val terminado: Boolean = false
)

/** Junta las respuestas y las guarda todas al final, para que volver atrás no deje nada repetido. */
class BienvenidaViewModel(private val app: GastosApp) : ViewModel() {

    private val _estado = MutableStateFlow(BienvenidaUiState())
    val estado: StateFlow<BienvenidaUiState> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            val guardadas = app.preferencias.preferencias.first()
            _estado.update { it.copy(periodo = guardadas.tipoPeriodo.aFormulario()) }
        }
    }

    fun cambiarPeriodo(periodo: PeriodoForm) = _estado.update { it.copy(periodo = periodo) }

    fun saltarPeriodo() {
        viewModelScope.launch {
            val guardado = app.preferencias.preferencias.first().tipoPeriodo.aFormulario()
            _estado.update { it.copy(periodo = guardado) }
            continuar()
        }
    }

    fun continuar() {
        val pasos = Paso.entries
        val siguiente = pasos.getOrNull(pasos.indexOf(_estado.value.paso) + 1)
        if (siguiente == null) terminar() else _estado.update { it.copy(paso = siguiente) }
    }

    fun retroceder() = _estado.update {
        it.copy(paso = Paso.entries[(it.paso.ordinal - 1).coerceAtLeast(0)])
    }

    fun terminar() {
        val e = _estado.value
        if (e.guardando || e.terminado) return
        _estado.update { it.copy(guardando = true) }
        viewModelScope.launch {
            e.periodo.tipo?.let { app.preferencias.guardarTipoPeriodo(it) }
            _estado.update { it.copy(guardando = false, terminado = true) }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                BienvenidaViewModel(this[APPLICATION_KEY] as GastosApp)
            }
        }
    }
}
