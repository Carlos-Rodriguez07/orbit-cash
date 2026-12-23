package kinox.orbitcash.ui.meta

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kinox.orbitcash.GastosApp
import kinox.orbitcash.Rutas
import kinox.orbitcash.data.GastosRepository
import kinox.orbitcash.data.entity.Meta
import kinox.orbitcash.domain.Dinero
import kinox.orbitcash.ui.components.CLAVE_ICONO_INICIAL
import kinox.orbitcash.ui.components.Campo
import kinox.orbitcash.ui.components.ErrorDeFormulario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FormularioMeta(
    val nombre: String = "",
    val conLimite: Boolean = true,
    val objetivo: String = "",
    val icono: String = CLAVE_ICONO_INICIAL,
    val saldoCentavos: Long = 0,
    val cargando: Boolean = false,
    val guardando: Boolean = false,
    val error: ErrorDeFormulario? = null,
    val guardado: Boolean = false
)

/** Sirve para agregar (id nulo) y para editar o eliminar una meta existente. */
class MetaFormViewModel(
    private val repo: GastosRepository,
    private val metaId: Long?
) : ViewModel() {

    val esEdicion: Boolean = metaId != null

    private val _form = MutableStateFlow(FormularioMeta(cargando = esEdicion))
    val form: StateFlow<FormularioMeta> = _form.asStateFlow()

    private var original: Meta? = null

    init {
        if (metaId != null) {
            viewModelScope.launch {
                val meta = repo.obtenerMeta(metaId)
                original = meta
                _form.value = if (meta == null) {
                    FormularioMeta(error = ErrorDeFormulario("No se encontró la meta"))
                } else {
                    FormularioMeta(
                        nombre = meta.nombre,
                        conLimite = meta.objetivoCentavos != null,
                        objetivo = meta.objetivoCentavos?.let(Dinero::aTextoEditable).orEmpty(),
                        icono = meta.icono,
                        saldoCentavos = repo.saldoMeta(meta.id)
                    )
                }
            }
        }
    }

    fun cambiarNombre(valor: String) = _form.update { it.copy(nombre = valor, error = null) }
    fun cambiarConLimite(valor: Boolean) = _form.update { it.copy(conLimite = valor, error = null) }
    fun cambiarObjetivo(valor: String) = _form.update { it.copy(objetivo = valor, error = null) }
    fun cambiarIcono(clave: String) = _form.update { it.copy(icono = clave) }

    fun guardar() {
        val f = _form.value
        if (f.cargando || f.guardando) return
        if (esEdicion && original == null) return

        val nombre = f.nombre.trim()
        if (nombre.isEmpty()) return mostrarError("Escribe un nombre", Campo.NOMBRE)
        val objetivo = if (f.conLimite) {
            Dinero.aCentavos(f.objetivo) ?: return mostrarError("Escribe un monto objetivo mayor que 0", Campo.MONTO)
        } else {
            null
        }

        _form.update { it.copy(guardando = true) }
        viewModelScope.launch {
            val existente = original
            if (existente == null) {
                repo.agregarMeta(Meta(nombre = nombre, objetivoCentavos = objetivo, icono = f.icono))
            } else {
                repo.actualizarMeta(existente.copy(nombre = nombre, objetivoCentavos = objetivo, icono = f.icono))
            }
            _form.update { it.copy(guardando = false, guardado = true) }
        }
    }

    fun eliminar() {
        val meta = original ?: return
        viewModelScope.launch {
            if (repo.eliminarMeta(meta)) {
                _form.update { it.copy(guardado = true) }
            } else {
                mostrarError("Retira primero el saldo de la meta para poder eliminarla")
            }
        }
    }

    private fun mostrarError(mensaje: String, campo: Campo? = null) =
        _form.update { it.copy(error = ErrorDeFormulario(mensaje, campo)) }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val id = createSavedStateHandle().get<Long>(Rutas.ARG_ID)?.takeIf { it != Rutas.SIN_ID }
                MetaFormViewModel((this[APPLICATION_KEY] as GastosApp).repositorio, id)
            }
        }
    }
}
