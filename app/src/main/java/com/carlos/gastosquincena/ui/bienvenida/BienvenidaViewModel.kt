package com.carlos.gastosquincena.ui.bienvenida

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.carlos.gastosquincena.GastosApp
import com.carlos.gastosquincena.data.entity.Frecuencia
import com.carlos.gastosquincena.data.entity.Movimiento
import com.carlos.gastosquincena.data.entity.Obligacion
import com.carlos.gastosquincena.data.entity.TipoMovimiento
import com.carlos.gastosquincena.domain.Dinero
import com.carlos.gastosquincena.domain.Recordatorios
import com.carlos.gastosquincena.ui.mas.PeriodoForm
import com.carlos.gastosquincena.ui.mas.aFormulario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class Paso { PORTADA, PERIODO, INGRESO, PAGO_FIJO }

data class PagoFijoInicial(
    val nombre: String = "",
    val monto: String = "",
    val dia: String = "",
    val avisar: Boolean = false
) {
    val esValido: Boolean
        get() = nombre.isNotBlank() && Dinero.aCentavos(monto) != null && dia.toIntOrNull() in 1..31
}

data class BienvenidaUiState(
    val paso: Paso = Paso.PORTADA,
    val periodo: PeriodoForm = PeriodoForm(),
    val ingreso: String = "",
    val pagoFijo: PagoFijoInicial = PagoFijoInicial(),
    /** Ya se había completado antes: no se vuelven a pedir ingreso ni pago fijo. */
    val repaso: Boolean = false,
    val guardando: Boolean = false,
    val terminado: Boolean = false
) {
    val pasos: List<Paso> get() = if (repaso) listOf(Paso.PORTADA, Paso.PERIODO) else Paso.entries
}

/** Junta las respuestas y las guarda todas al final, para que volver atrás no deje nada repetido. */
class BienvenidaViewModel(private val app: GastosApp) : ViewModel() {

    private val _estado = MutableStateFlow(BienvenidaUiState())
    val estado: StateFlow<BienvenidaUiState> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            val guardadas = app.preferencias.preferencias.first()
            _estado.update { it.copy(periodo = guardadas.tipoPeriodo.aFormulario(), repaso = guardadas.onboardingCompletado) }
        }
    }

    fun cambiarPeriodo(periodo: PeriodoForm) = _estado.update { it.copy(periodo = periodo) }

    fun cambiarIngreso(monto: String) = _estado.update { it.copy(ingreso = monto) }
    fun cambiarPagoFijo(pago: PagoFijoInicial) = _estado.update { it.copy(pagoFijo = pago) }

    fun saltarIngreso() {
        cambiarIngreso("")
        continuar()
    }

    fun saltarPagoFijo() {
        cambiarPagoFijo(PagoFijoInicial())
        continuar()
    }

    fun saltarPeriodo() {
        viewModelScope.launch {
            val guardado = app.preferencias.preferencias.first().tipoPeriodo.aFormulario()
            _estado.update { it.copy(periodo = guardado) }
            continuar()
        }
    }

    fun continuar() {
        val e = _estado.value
        val siguiente = e.pasos.getOrNull(e.pasos.indexOf(e.paso) + 1)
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
            if (!e.repaso) guardarPrimerosDatos(e)
            _estado.update { it.copy(guardando = false, terminado = true) }
        }
    }

    private suspend fun guardarPrimerosDatos(e: BienvenidaUiState) {
        val repo = app.repositorio
        Dinero.aCentavos(e.ingreso)?.let { centavos ->
            repo.agregarMovimiento(
                Movimiento(
                    tipo = TipoMovimiento.INGRESO,
                    montoCentavos = centavos,
                    descripcion = "Salario",
                    fecha = LocalDate.now().toEpochDay(),
                    categoriaId = repo.categoriaPorNombre("Salario")?.id
                )
            )
        }
        val pago = e.pagoFijo
        if (!pago.esValido) return
        repo.agregarObligacion(
            Obligacion(
                nombre = pago.nombre.trim(),
                montoCentavos = Dinero.aCentavos(pago.monto)!!,
                diaVencimiento = pago.dia.toInt(),
                frecuencia = Frecuencia.MENSUAL,
                categoriaId = repo.categoriaPorNombre(if (pago.nombre == "Alquiler") "Vivienda" else "Servicios")?.id
            )
        )
        if (pago.avisar) app.guardarRecordatorios(Recordatorios(activos = true))
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                BienvenidaViewModel(this[APPLICATION_KEY] as GastosApp)
            }
        }
    }
}
