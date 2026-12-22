package com.carlos.gastosquincena.ui.mas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.carlos.gastosquincena.GastosApp
import com.carlos.gastosquincena.data.PreferenciasRepository
import com.carlos.gastosquincena.domain.CalendarioPeriodos
import com.carlos.gastosquincena.domain.TipoPeriodo
import com.carlos.gastosquincena.domain.ULTIMO_DIA
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

/** "Cada quincena · 15 y último día" */
fun TipoPeriodo.descripcion(): String {
    fun dia(d: Int) = if (d == ULTIMO_DIA) "último día" else "$d"
    return when (this) {
        is TipoPeriodo.Quincenal -> "Cada quincena · ${dia(primerPago)} y ${dia(segundoPago)}"
        is TipoPeriodo.Mensual -> "Cada mes · " + if (diaPago == ULTIMO_DIA) "último día" else "día $diaPago"
    }
}

data class PeriodoForm(
    val mensual: Boolean = false,
    val primerPago: String = "15",
    val segundoPago: String = "$ULTIMO_DIA",
    val diaPago: String = "$ULTIMO_DIA",
    val cargando: Boolean = true,
    val guardado: Boolean = false
) {
    /** null si los días escritos no sirven. */
    val tipo: TipoPeriodo?
        get() {
            fun dia(texto: String) = texto.toIntOrNull()?.takeIf { it in 1..31 }?.let(TipoPeriodo::normalizarDia)
            if (mensual) return dia(diaPago)?.let { TipoPeriodo.Mensual(it) }
            val primero = dia(primerPago) ?: return null
            val segundo = dia(segundoPago) ?: return null
            return if (TipoPeriodo.diasValidos(primero, segundo)) TipoPeriodo.Quincenal(primero, segundo) else null
        }

    /** Qué corregir, o null si todo está bien. No regaña por un campo que todavía está vacío. */
    val error: String?
        get() = when {
            tipo != null || (if (mensual) diaPago else primerPago).isEmpty() || !mensual && segundoPago.isEmpty() -> null
            mensual -> "Escribe un día entre 1 y 31."
            else -> "Escribe dos días en orden, con al menos ${TipoPeriodo.DIAS_MINIMOS_ENTRE_PAGOS} días entre " +
                "un pago y el siguiente. Por ejemplo, 15 y 31."
        }

    /** Fechas del periodo en que cae [hoy], ej. "16–31 dic". */
    fun rangoActual(hoy: LocalDate): String? = tipo?.let { CalendarioPeriodos(tipo = it) }?.let { it.rango(it.de(hoy)) }
}

fun TipoPeriodo.aFormulario() = when (this) {
    is TipoPeriodo.Quincenal -> PeriodoForm(primerPago = "$primerPago", segundoPago = "$segundoPago")
    is TipoPeriodo.Mensual -> PeriodoForm(mensual = true, diaPago = "$diaPago")
}

class PeriodoViewModel(private val ajustes: PreferenciasRepository) : ViewModel() {

    private val _form = MutableStateFlow(PeriodoForm())
    val form: StateFlow<PeriodoForm> = _form.asStateFlow()

    init {
        viewModelScope.launch {
            _form.value = ajustes.preferencias.first().tipoPeriodo.aFormulario().copy(cargando = false)
        }
    }

    fun cambiar(nuevo: PeriodoForm) = _form.update { nuevo }

    fun guardar() {
        val tipo = _form.value.tipo ?: return
        viewModelScope.launch {
            ajustes.guardarTipoPeriodo(tipo)
            _form.update { it.copy(guardado = true) }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                PeriodoViewModel((this[APPLICATION_KEY] as GastosApp).preferencias)
            }
        }
    }
}
