package com.carlos.gastosquincena.ui.respaldo

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.carlos.gastosquincena.GastosApp
import com.carlos.gastosquincena.data.PreferenciasRepository
import com.carlos.gastosquincena.data.RespaldoRepository
import com.carlos.gastosquincena.data.RevisionRespaldo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class RespaldoUiState(
    val ocupado: Boolean = false,
    val mensaje: String? = null,
    val error: String? = null,
    /** La copia elegida ya se revisó y falta que el usuario acepte reemplazar sus datos. */
    val porConfirmar: Boolean = false,
    val hayCopiaPrevia: Boolean = false,
    /** null si nunca se ha guardado una copia. */
    val ultimaCopia: LocalDate? = null,
    val reiniciar: Boolean = false
)

class RespaldoViewModel(
    private val respaldo: RespaldoRepository,
    private val preferencias: PreferenciasRepository
) : ViewModel() {

    private val _estado = MutableStateFlow(RespaldoUiState())
    val estado: StateFlow<RespaldoUiState> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            val hay = respaldo.hayCopiaPrevia()
            _estado.update { it.copy(hayCopiaPrevia = hay) }
        }
        viewModelScope.launch {
            preferencias.preferencias.collect { guardadas ->
                val fecha = guardadas.ultimoRespaldo?.let(LocalDate::ofEpochDay)
                _estado.update { it.copy(ultimaCopia = fecha) }
            }
        }
    }

    fun exportar(destino: Uri) =
        ejecutar("No se pudo guardar la copia. Si quedó un archivo, bórralo: está incompleto.") {
            respaldo.exportar(destino)
            preferencias.guardarUltimoRespaldo(LocalDate.now().toEpochDay())
            _estado.update { it.copy(mensaje = "Copia guardada.") }
        }

    fun exportarCsv(destino: Uri) =
        ejecutar("No se pudo exportar. Si quedó un archivo, bórralo: está incompleto.") {
            respaldo.exportarCsv(destino)
            _estado.update { it.copy(mensaje = "Actividad exportada.") }
        }

    fun elegirCopia(origen: Uri) = revisar { respaldo.prepararImportacion(origen) }

    fun elegirCopiaPrevia() = revisar { respaldo.prepararCopiaPrevia() }

    private fun revisar(preparar: suspend () -> RevisionRespaldo) = ejecutar("No se pudo leer el archivo.") {
        val revision = preparar()
        _estado.update {
            when (revision) {
                RevisionRespaldo.VALIDO -> it.copy(porConfirmar = true)
                RevisionRespaldo.INVALIDO ->
                    it.copy(error = "Este archivo no es una copia de OrbitCash o está dañado.")
                RevisionRespaldo.VERSION_NUEVA ->
                    it.copy(error = "Esta copia se hizo con una versión más nueva. Actualiza la app y vuelve a intentarlo.")
            }
        }
    }

    fun confirmar() {
        _estado.update { it.copy(porConfirmar = false) }
        ejecutar("No se pudo restaurar la copia. Tus datos siguen como estaban.") {
            respaldo.confirmarImportacion()
            _estado.update { it.copy(reiniciar = true) }
        }
    }

    fun cancelar() {
        _estado.update { it.copy(porConfirmar = false) }
        viewModelScope.launch { respaldo.descartarImportacion() }
    }

    private fun ejecutar(mensajeError: String, accion: suspend () -> Unit) {
        if (_estado.value.ocupado) return
        _estado.update { it.copy(ocupado = true, mensaje = null, error = null) }
        viewModelScope.launch {
            try {
                accion()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // El archivo puede estar en la nube o en otra app, y cada una falla con su propio error.
                _estado.update { it.copy(error = mensajeError) }
            } finally {
                _estado.update { it.copy(ocupado = false) }
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as GastosApp
                RespaldoViewModel(app.respaldo, app.preferencias)
            }
        }
    }
}
