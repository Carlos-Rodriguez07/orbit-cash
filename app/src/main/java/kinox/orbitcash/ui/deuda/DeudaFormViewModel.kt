package kinox.orbitcash.ui.deuda

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import java.time.LocalDate
import kinox.orbitcash.GastosApp
import kinox.orbitcash.Rutas
import kinox.orbitcash.data.entity.Deuda
import kinox.orbitcash.domain.DeudaEnCuotas
import kinox.orbitcash.domain.Dinero
import kinox.orbitcash.domain.Recordatorios
import kinox.orbitcash.domain.conDiaDePago
import kinox.orbitcash.domain.proximaFecha
import kinox.orbitcash.ui.components.Campo
import kinox.orbitcash.ui.components.ErrorDeFormulario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 50 años: más que cualquier préstamo, y evita que un error de dedo dé cuentas absurdas. */
private const val MESES_MAXIMOS = 600

data class FormularioDeuda(
    val nombre: String = "",
    val meses: String = "",
    val cuota: String = "",
    val diaPago: String = "",
    val pagadas: String = "",
    /** Los recordatorios de la app como están guardados; null mientras se leen. */
    val recordatorios: Recordatorios? = null,
    /** Encenderlos al guardar; solo se pregunta si están apagados. */
    val avisar: Boolean = false,
    val cargando: Boolean = false,
    val guardando: Boolean = false,
    val error: ErrorDeFormulario? = null,
    val guardado: Boolean = false
) {
    val mesesLeidos: Int? get() = meses.trim().toIntOrNull()?.takeIf { it in 1..MESES_MAXIMOS }

    /** Vacío es que aún no se ha pagado ninguna. */
    val pagadasLeidas: Int? get() = if (pagadas.isBlank()) 0 else pagadas.trim().toIntOrNull()?.takeIf { it >= 0 }

    /** La cuenta que hace la app mientras se escribe; null si aún faltan datos. */
    val cuentas: DeudaEnCuotas?
        get() {
            val meses = mesesLeidos ?: return null
            val pagadas = pagadasLeidas?.takeIf { it <= meses } ?: return null
            val cuota = Dinero.aCentavos(cuota) ?: return null
            return DeudaEnCuotas(
                Deuda(nombre = nombre, cuotaCentavos = cuota, meses = meses, pagadasAntes = pagadas, diaPago = 1, inicio = 0)
            )
        }
}

/** Sirve para agregar (id nulo) y para editar una deuda por cuotas existente. */
class DeudaFormViewModel(
    private val app: GastosApp,
    private val deudaId: Long?
) : ViewModel() {

    private val repo = app.repositorio

    val esEdicion: Boolean = deudaId != null

    private val _form = MutableStateFlow(FormularioDeuda(cargando = esEdicion))
    val form: StateFlow<FormularioDeuda> = _form.asStateFlow()

    // Se conserva para no perder lo que el formulario no muestra (id, inicio, pagos hechos).
    private var original: DeudaEnCuotas? = null

    init {
        viewModelScope.launch {
            if (deudaId != null) {
                val existente = repo.obtenerDeuda(deudaId)
                original = existente
                _form.value = if (existente == null) {
                    FormularioDeuda(error = ErrorDeFormulario("No se encontró la deuda"))
                } else {
                    FormularioDeuda(
                        nombre = existente.deuda.nombre,
                        meses = existente.deuda.meses.toString(),
                        cuota = Dinero.aTextoEditable(existente.deuda.cuotaCentavos),
                        diaPago = existente.deuda.diaPago.toString(),
                        pagadas = existente.pagadas.toString()
                    )
                }
            }
            val guardados = app.preferencias.preferencias.first().recordatorios
            _form.update { it.copy(recordatorios = guardados) }
        }
    }

    fun cambiarNombre(valor: String) = _form.update { it.copy(nombre = valor, error = null) }
    fun cambiarMeses(valor: String) = _form.update { it.copy(meses = valor, error = null) }
    fun cambiarCuota(valor: String) = _form.update { it.copy(cuota = valor, error = null) }
    fun cambiarDiaPago(valor: String) = _form.update { it.copy(diaPago = valor, error = null) }
    fun cambiarPagadas(valor: String) = _form.update { it.copy(pagadas = valor, error = null) }
    fun cambiarAvisar(valor: Boolean) = _form.update { it.copy(avisar = valor) }

    fun guardar() {
        val f = _form.value
        if (f.cargando || f.guardando) return
        if (esEdicion && original == null) return

        val nombre = f.nombre.trim()
        if (nombre.isEmpty()) return mostrarError("Escribe un nombre", Campo.NOMBRE)
        val meses = f.mesesLeidos ?: return mostrarError("Escribe cuántos meses, de 1 a $MESES_MAXIMOS", Campo.MESES)
        val cuota = Dinero.aCentavos(f.cuota) ?: return mostrarError("Escribe un monto mayor que 0", Campo.MONTO)
        val dia = f.diaPago.trim().toIntOrNull()?.takeIf { it in 1..31 }
            ?: return mostrarError("Escribe un día entre 1 y 31", Campo.DIA)
        val pagadas = f.pagadasLeidas ?: return mostrarError("Escribe un número, o 0", Campo.PAGADAS)
        val hechos = original?.hechos?.size ?: 0
        if (pagadas > meses) return mostrarError("Son más que las $meses cuotas en total", Campo.PAGADAS)
        if (pagadas < hechos) {
            return mostrarError("Ya pagaste $hechos desde la app. Para quitar una, bórrala en Inicio", Campo.PAGADAS)
        }

        _form.update { it.copy(guardando = true) }
        viewModelScope.launch {
            val hoy = LocalDate.now()
            val existente = original
            if (existente == null) {
                repo.agregarDeuda(
                    Deuda(
                        nombre = nombre, cuotaCentavos = cuota, meses = meses, pagadasAntes = pagadas,
                        diaPago = dia, inicio = proximaFecha(dia, hoy).toEpochDay()
                    )
                )
            } else {
                repo.actualizarDeuda(
                    existente.conDiaDePago(dia, hoy).copy(
                        nombre = nombre, cuotaCentavos = cuota, meses = meses, pagadasAntes = pagadas - hechos
                    )
                )
            }
            if (f.avisar) f.recordatorios?.let { app.guardarRecordatorios(it.copy(activos = true)) }
            _form.update { it.copy(guardando = false, guardado = true) }
        }
    }

    /** Deja de salir en los próximos pagos, pero no se borra: se puede reactivar desde Pagos. */
    fun ocultar() {
        val deuda = original?.deuda ?: return
        viewModelScope.launch {
            repo.archivarDeuda(deuda.id)
            _form.update { it.copy(guardado = true) }
        }
    }

    private fun mostrarError(mensaje: String, campo: Campo? = null) =
        _form.update { it.copy(error = ErrorDeFormulario(mensaje, campo)) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val id = createSavedStateHandle().get<Long>(Rutas.ARG_ID)?.takeIf { it != Rutas.SIN_ID }
                DeudaFormViewModel(this[APPLICATION_KEY] as GastosApp, id)
            }
        }
    }
}
