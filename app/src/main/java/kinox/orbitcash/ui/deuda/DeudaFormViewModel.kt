package kinox.orbitcash.ui.deuda

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kinox.orbitcash.GastosApp
import kinox.orbitcash.Rutas
import kinox.orbitcash.data.GastosRepository
import kinox.orbitcash.data.entity.Deuda
import kinox.orbitcash.domain.Dinero
import kinox.orbitcash.ui.components.Campo
import kinox.orbitcash.ui.components.ErrorDeFormulario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FormularioDeuda(
    val nombre: String = "",
    val saldo: String = "",
    val tasaAnual: String = "",
    val pagoMinimo: String = "",
    val diaPago: String = "",
    val diaCorte: String = "",
    val cargando: Boolean = false,
    val guardando: Boolean = false,
    val error: ErrorDeFormulario? = null,
    val guardado: Boolean = false
)

/** Sirve para agregar (id nulo) y para editar una deuda existente. */
class DeudaFormViewModel(
    private val repo: GastosRepository,
    private val deudaId: Long?
) : ViewModel() {

    val esEdicion: Boolean = deudaId != null

    private val _form = MutableStateFlow(FormularioDeuda(cargando = esEdicion))
    val form: StateFlow<FormularioDeuda> = _form.asStateFlow()

    // Se conserva para no perder los campos que el formulario no muestra (id, activa).
    private var original: Deuda? = null

    init {
        if (deudaId != null) {
            viewModelScope.launch {
                val deuda = repo.obtenerDeuda(deudaId)
                original = deuda
                _form.value = if (deuda == null) {
                    FormularioDeuda(error = ErrorDeFormulario("No se encontró la deuda"))
                } else {
                    FormularioDeuda(
                        nombre = deuda.nombre,
                        saldo = Dinero.aTextoEditable(deuda.saldoCentavos),
                        tasaAnual = deuda.tasaAnual.toBigDecimal().stripTrailingZeros().toPlainString(),
                        pagoMinimo = Dinero.aTextoEditable(deuda.pagoMinimoCentavos),
                        diaPago = deuda.diaPago.toString(),
                        diaCorte = deuda.diaCorte?.toString().orEmpty()
                    )
                }
            }
        }
    }

    fun cambiarNombre(valor: String) = _form.update { it.copy(nombre = valor, error = null) }
    fun cambiarSaldo(valor: String) = _form.update { it.copy(saldo = valor, error = null) }
    fun cambiarTasaAnual(valor: String) = _form.update { it.copy(tasaAnual = valor, error = null) }
    fun cambiarPagoMinimo(valor: String) = _form.update { it.copy(pagoMinimo = valor, error = null) }
    fun cambiarDiaPago(valor: String) = _form.update { it.copy(diaPago = valor, error = null) }
    fun cambiarDiaCorte(valor: String) = _form.update { it.copy(diaCorte = valor, error = null) }

    fun guardar() {
        val f = _form.value
        if (f.cargando || f.guardando) return
        if (esEdicion && original == null) return

        val nombre = f.nombre.trim()
        if (nombre.isEmpty()) return mostrarError("Escribe un nombre", Campo.NOMBRE)
        val saldo = Dinero.aCentavos(f.saldo)
            ?: return mostrarError("Escribe un saldo válido mayor que 0", Campo.MONTO)
        val tasa = f.tasaAnual.trim().replace(",", ".").toDoubleOrNull()?.takeIf { it in 0.0..1000.0 }
            ?: return mostrarError("Escribe un número, o 0 si no cobra interés", Campo.INTERES)
        val pagoMinimo = Dinero.aCentavos(f.pagoMinimo)
            ?: return mostrarError("Escribe un monto mayor que 0", Campo.PAGO_MINIMO)
        val diaPago = leerDia(f.diaPago)
            ?: return mostrarError("Escribe un día entre 1 y 31", Campo.DIA)
        val diaCorte = if (f.diaCorte.isBlank()) {
            null
        } else {
            leerDia(f.diaCorte) ?: return mostrarError("Escribe un día entre 1 y 31", Campo.DIA_CORTE)
        }

        _form.update { it.copy(guardando = true) }
        viewModelScope.launch {
            val existente = original
            if (existente == null) {
                repo.agregarDeuda(
                    Deuda(
                        nombre = nombre,
                        saldoCentavos = saldo,
                        tasaAnual = tasa,
                        pagoMinimoCentavos = pagoMinimo,
                        diaPago = diaPago,
                        diaCorte = diaCorte
                    )
                )
            } else {
                repo.actualizarDeuda(
                    existente.copy(
                        nombre = nombre,
                        saldoCentavos = saldo,
                        tasaAnual = tasa,
                        pagoMinimoCentavos = pagoMinimo,
                        diaPago = diaPago,
                        diaCorte = diaCorte
                    )
                )
            }
            _form.update { it.copy(guardando = false, guardado = true) }
        }
    }

    /** Deja de salir en los próximos pagos, pero no se borra: se puede reactivar desde Deudas. */
    fun ocultar() {
        val deuda = original ?: return
        viewModelScope.launch {
            repo.archivarDeuda(deuda.id)
            _form.update { it.copy(guardado = true) }
        }
    }

    private fun leerDia(texto: String): Int? = texto.trim().toIntOrNull()?.takeIf { it in 1..31 }

    private fun mostrarError(mensaje: String, campo: Campo? = null) =
        _form.update { it.copy(error = ErrorDeFormulario(mensaje, campo)) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val id = createSavedStateHandle().get<Long>(Rutas.ARG_ID)?.takeIf { it != Rutas.SIN_ID }
                DeudaFormViewModel((this[APPLICATION_KEY] as GastosApp).repositorio, id)
            }
        }
    }
}
