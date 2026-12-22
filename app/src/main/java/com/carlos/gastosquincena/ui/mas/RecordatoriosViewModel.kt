package com.carlos.gastosquincena.ui.mas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.carlos.gastosquincena.GastosApp
import com.carlos.gastosquincena.domain.Recordatorios
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Ej.: 9 -> "9:00 a. m.", 12 -> "12:00 m.", 18 -> "6:00 p. m." */
fun textoHora(hora: Int): String = when {
    hora == 0 -> "12:00 a. m."
    hora < 12 -> "$hora:00 a. m."
    hora == 12 -> "12:00 m."
    else -> "${hora - 12}:00 p. m."
}

fun textoDiasAntes(dias: Int): String = when (dias) {
    0 -> "El mismo día"
    1 -> "1 día antes"
    else -> "$dias días antes"
}

fun Recordatorios.descripcion(): String =
    if (activos) "${textoDiasAntes(diasAntes)}, a las ${textoHora(hora)}" else "Desactivados"

class RecordatoriosViewModel(private val app: GastosApp) : ViewModel() {

    /** null mientras se leen. */
    val recordatorios: StateFlow<Recordatorios?> = app.preferencias.preferencias
        .map { it.recordatorios }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun permitidos(): Boolean = app.avisos.permitidos()

    fun cambiar(nuevos: Recordatorios) {
        viewModelScope.launch { app.guardarRecordatorios(nuevos) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                RecordatoriosViewModel(this[APPLICATION_KEY] as GastosApp)
            }
        }
    }
}
