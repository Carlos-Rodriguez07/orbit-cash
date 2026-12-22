package com.carlos.gastosquincena.ui.respaldo

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.carlos.gastosquincena.GastosApp
import com.carlos.gastosquincena.data.RespaldoRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class EstadoRespaldo { LISTO, GUARDANDO, GUARDADO, ERROR }

class RespaldoViewModel(private val respaldo: RespaldoRepository) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoRespaldo.LISTO)
    val estado: StateFlow<EstadoRespaldo> = _estado.asStateFlow()

    fun exportar(destino: Uri) {
        if (_estado.value == EstadoRespaldo.GUARDANDO) return
        _estado.value = EstadoRespaldo.GUARDANDO
        viewModelScope.launch {
            _estado.value = try {
                respaldo.exportar(destino)
                EstadoRespaldo.GUARDADO
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // El destino puede ser la nube u otra app, y cada una falla con su propio error.
                EstadoRespaldo.ERROR
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                RespaldoViewModel((this[APPLICATION_KEY] as GastosApp).respaldo)
            }
        }
    }
}
