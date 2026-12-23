package kinox.orbitcash.ui.movimiento

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import java.time.LocalDate
import kinox.orbitcash.GastosApp
import kinox.orbitcash.Rutas
import kinox.orbitcash.data.GastosRepository
import kinox.orbitcash.data.entity.Categoria
import kinox.orbitcash.data.entity.Movimiento
import kinox.orbitcash.data.entity.TipoMovimiento
import kinox.orbitcash.domain.Dinero
import kinox.orbitcash.domain.TecladoMonto
import kinox.orbitcash.ui.components.Campo
import kinox.orbitcash.ui.components.ErrorDeFormulario
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FormularioMovimiento(
    val tipo: TipoMovimiento = TipoMovimiento.GASTO,
    val monto: String = "",
    val descripcion: String = "",
    val categoriaId: Long? = null,
    val fecha: LocalDate = LocalDate.now(),
    val cargando: Boolean = false,
    val guardando: Boolean = false,
    val error: ErrorDeFormulario? = null,
    val guardado: Boolean = false
)

/** Sirve para agregar (id nulo) y para editar un movimiento existente. */
@OptIn(ExperimentalCoroutinesApi::class)
class NuevoMovimientoViewModel(
    private val repo: GastosRepository,
    private val movimientoId: Long?,
    empezarEnIngreso: Boolean = false
) : ViewModel() {

    val esEdicion: Boolean = movimientoId != null

    private val _form = MutableStateFlow(
        FormularioMovimiento(
            tipo = if (empezarEnIngreso) TipoMovimiento.INGRESO else TipoMovimiento.GASTO,
            cargando = esEdicion
        )
    )
    val form: StateFlow<FormularioMovimiento> = _form.asStateFlow()

    // Se conserva para no perder los campos que el formulario no muestra (id y enlaces de pago).
    private var original: Movimiento? = null

    init {
        if (movimientoId != null) {
            viewModelScope.launch {
                val movimiento = repo.obtenerMovimiento(movimientoId)
                original = movimiento
                _form.value = if (movimiento == null) {
                    FormularioMovimiento(error = ErrorDeFormulario("No se encontró este registro"))
                } else {
                    FormularioMovimiento(
                        tipo = movimiento.tipo,
                        monto = Dinero.aTextoEditable(movimiento.montoCentavos),
                        descripcion = movimiento.descripcion,
                        categoriaId = movimiento.categoriaId,
                        fecha = LocalDate.ofEpochDay(movimiento.fecha)
                    )
                }
            }
        }
    }

    /** Las categorías cambian según si es ingreso o gasto. */
    val categorias: StateFlow<List<Categoria>> = _form
        .map { it.tipo }
        .distinctUntilChanged()
        .flatMapLatest { repo.categorias(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun cambiarTipo(tipo: TipoMovimiento) =
        _form.update { if (it.tipo == tipo) it else it.copy(tipo = tipo, categoriaId = null, error = null) }

    fun presionarTecla(tecla: Char) =
        _form.update { it.copy(monto = TecladoMonto.agregar(it.monto, tecla), error = null) }

    fun borrarTecla() = _form.update { it.copy(monto = TecladoMonto.borrar(it.monto), error = null) }

    fun cambiarMonto(valor: String) = _form.update { it.copy(monto = valor, error = null) }
    fun cambiarDescripcion(valor: String) = _form.update { it.copy(descripcion = valor, error = null) }
    fun cambiarCategoria(id: Long) = _form.update { it.copy(categoriaId = id, error = null) }
    fun cambiarFecha(fecha: LocalDate) = _form.update { it.copy(fecha = fecha) }

    fun crearCategoria(nombre: String, icono: String) {
        viewModelScope.launch {
            val tipo = _form.value.tipo
            val id = repo.agregarCategoria(Categoria(nombre = nombre, tipo = tipo, icono = icono))
            _form.update { if (it.tipo == tipo) it.copy(categoriaId = id, error = null) else it }
        }
    }

    /** null si se está agregando o el registro ya no existe. */
    val idParaEliminar: Long? get() = original?.id

    fun guardar() {
        val f = _form.value
        if (f.cargando || f.guardando) return
        if (esEdicion && original == null) return

        val centavos = Dinero.aCentavos(f.monto)
        val error = when {
            centavos == null -> ErrorDeFormulario("Escribe un monto mayor que 0", Campo.MONTO)
            f.categoriaId == null -> ErrorDeFormulario("Elige una categoría", Campo.CATEGORIA)
            else -> null
        }
        if (error != null) {
            _form.update { it.copy(error = error) }
            return
        }
        _form.update { it.copy(guardando = true) }
        viewModelScope.launch {
            // Sin descripción se usa el nombre de la categoría.
            val descripcion = f.descripcion.trim().ifEmpty { repo.nombreDeCategoria(f.categoriaId!!) }
            val existente = original
            if (existente == null) {
                repo.agregarMovimiento(
                    Movimiento(
                        tipo = f.tipo,
                        montoCentavos = centavos!!,
                        descripcion = descripcion,
                        fecha = f.fecha.toEpochDay(),
                        categoriaId = f.categoriaId
                    )
                )
            } else {
                repo.actualizarMovimiento(
                    existente.copy(
                        tipo = f.tipo,
                        montoCentavos = centavos!!,
                        descripcion = descripcion,
                        fecha = f.fecha.toEpochDay(),
                        categoriaId = f.categoriaId
                    )
                )
            }
            _form.update { it.copy(guardando = false, guardado = true) }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val argumentos = createSavedStateHandle()
                val id = argumentos.get<Long>(Rutas.ARG_ID)?.takeIf { it != Rutas.SIN_ID }
                NuevoMovimientoViewModel(
                    (this[APPLICATION_KEY] as GastosApp).repositorio, id, argumentos[Rutas.ARG_INGRESO] ?: false
                )
            }
        }
    }
}
