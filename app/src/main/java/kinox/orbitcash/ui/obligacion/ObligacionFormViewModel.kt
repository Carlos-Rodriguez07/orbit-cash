package kinox.orbitcash.ui.obligacion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kinox.orbitcash.GastosApp
import kinox.orbitcash.Rutas
import kinox.orbitcash.data.GastosRepository
import kinox.orbitcash.data.entity.Categoria
import kinox.orbitcash.data.entity.Frecuencia
import kinox.orbitcash.data.entity.Obligacion
import kinox.orbitcash.data.entity.TipoMovimiento
import kinox.orbitcash.domain.Dinero
import kinox.orbitcash.ui.components.Campo
import kinox.orbitcash.ui.components.ErrorDeFormulario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FormularioObligacion(
    val nombre: String = "",
    val monto: String = "",
    val diaVencimiento: String = "",
    val frecuencia: Frecuencia = Frecuencia.MENSUAL,
    val categoriaId: Long? = null,
    val cargando: Boolean = false,
    val guardando: Boolean = false,
    val error: ErrorDeFormulario? = null,
    val guardado: Boolean = false
)

/** Sirve para agregar (id nulo) y para editar una obligación existente. */
class ObligacionFormViewModel(
    private val repo: GastosRepository,
    private val obligacionId: Long?
) : ViewModel() {

    val esEdicion: Boolean = obligacionId != null

    private val _form = MutableStateFlow(FormularioObligacion(cargando = esEdicion))
    val form: StateFlow<FormularioObligacion> = _form.asStateFlow()

    val categorias: StateFlow<List<Categoria>> = repo.categorias(TipoMovimiento.GASTO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Se conserva para no perder los campos que el formulario no muestra (id, activa).
    private var original: Obligacion? = null

    init {
        if (obligacionId != null) {
            viewModelScope.launch {
                val obligacion = repo.obtenerObligacion(obligacionId)
                original = obligacion
                _form.value = if (obligacion == null) {
                    FormularioObligacion(error = ErrorDeFormulario("No se encontró el pago fijo"))
                } else {
                    FormularioObligacion(
                        nombre = obligacion.nombre,
                        monto = Dinero.aTextoEditable(obligacion.montoCentavos),
                        diaVencimiento = obligacion.diaVencimiento.toString(),
                        frecuencia = obligacion.frecuencia,
                        categoriaId = obligacion.categoriaId
                    )
                }
            }
        }
    }

    fun cambiarNombre(valor: String) = _form.update { it.copy(nombre = valor, error = null) }
    fun cambiarMonto(valor: String) = _form.update { it.copy(monto = valor, error = null) }
    fun cambiarDia(valor: String) = _form.update { it.copy(diaVencimiento = valor, error = null) }
    fun cambiarFrecuencia(valor: Frecuencia) = _form.update { it.copy(frecuencia = valor, error = null) }
    fun cambiarCategoria(id: Long) = _form.update { it.copy(categoriaId = id, error = null) }

    fun crearCategoria(nombre: String, icono: String) {
        viewModelScope.launch {
            val id = repo.agregarCategoria(
                Categoria(nombre = nombre, tipo = TipoMovimiento.GASTO, icono = icono)
            )
            cambiarCategoria(id)
        }
    }

    fun guardar() {
        val f = _form.value
        if (f.cargando || f.guardando) return
        if (esEdicion && original == null) return

        val nombre = f.nombre.trim()
        if (nombre.isEmpty()) return mostrarError("Escribe un nombre", Campo.NOMBRE)
        val monto = Dinero.aCentavos(f.monto)
            ?: return mostrarError("Escribe un monto mayor que 0", Campo.MONTO)
        // En QUINCENAL el día es el de la 1.ª quincena; en la 2.ª vence ese día + 15.
        val diaMaximo = if (f.frecuencia == Frecuencia.QUINCENAL) 15 else 31
        val dia = f.diaVencimiento.trim().toIntOrNull()?.takeIf { it in 1..diaMaximo }
            ?: return mostrarError("Escribe un día entre 1 y $diaMaximo", Campo.DIA)
        val categoriaId = f.categoriaId ?: return mostrarError("Elige una categoría", Campo.CATEGORIA)

        _form.update { it.copy(guardando = true) }
        viewModelScope.launch {
            val existente = original
            if (existente == null) {
                repo.agregarObligacion(
                    Obligacion(
                        nombre = nombre,
                        montoCentavos = monto,
                        diaVencimiento = dia,
                        frecuencia = f.frecuencia,
                        categoriaId = categoriaId
                    )
                )
            } else {
                repo.actualizarObligacion(
                    existente.copy(
                        nombre = nombre,
                        montoCentavos = monto,
                        diaVencimiento = dia,
                        frecuencia = f.frecuencia,
                        categoriaId = categoriaId
                    )
                )
            }
            _form.update { it.copy(guardando = false, guardado = true) }
        }
    }

    /** Deja de salir en los próximos pagos, pero no se borra: se puede reactivar desde Pagos fijos. */
    fun ocultar() {
        val obligacion = original ?: return
        viewModelScope.launch {
            repo.archivarObligacion(obligacion.id)
            _form.update { it.copy(guardado = true) }
        }
    }

    private fun mostrarError(mensaje: String, campo: Campo? = null) =
        _form.update { it.copy(error = ErrorDeFormulario(mensaje, campo)) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val id = createSavedStateHandle().get<Long>(Rutas.ARG_ID)?.takeIf { it != Rutas.SIN_ID }
                ObligacionFormViewModel((this[APPLICATION_KEY] as GastosApp).repositorio, id)
            }
        }
    }
}
