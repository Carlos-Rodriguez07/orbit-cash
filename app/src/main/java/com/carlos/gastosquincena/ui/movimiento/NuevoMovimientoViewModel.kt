package com.carlos.gastosquincena.ui.movimiento

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.carlos.gastosquincena.GastosApp
import com.carlos.gastosquincena.data.GastosRepository
import com.carlos.gastosquincena.data.entity.Categoria
import com.carlos.gastosquincena.data.entity.Movimiento
import com.carlos.gastosquincena.data.entity.TipoMovimiento
import com.carlos.gastosquincena.domain.Dinero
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
import java.time.LocalDate

data class FormularioMovimiento(
    val tipo: TipoMovimiento = TipoMovimiento.GASTO,
    val monto: String = "",
    val descripcion: String = "",
    val categoriaId: Long? = null,
    val fecha: LocalDate = LocalDate.now(),
    val error: String? = null,
    val guardado: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class NuevoMovimientoViewModel(private val repo: GastosRepository) : ViewModel() {

    private val _form = MutableStateFlow(FormularioMovimiento())
    val form: StateFlow<FormularioMovimiento> = _form.asStateFlow()

    /** Las categorías cambian según si es ingreso o gasto. */
    val categorias: StateFlow<List<Categoria>> = _form
        .map { it.tipo }
        .distinctUntilChanged()
        .flatMapLatest { repo.categorias(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun cambiarTipo(tipo: TipoMovimiento) =
        _form.update { if (it.tipo == tipo) it else it.copy(tipo = tipo, categoriaId = null) }

    fun cambiarMonto(valor: String) = _form.update { it.copy(monto = valor, error = null) }
    fun cambiarDescripcion(valor: String) = _form.update { it.copy(descripcion = valor, error = null) }
    fun cambiarCategoria(id: Long) = _form.update { it.copy(categoriaId = id) }
    fun cambiarFecha(fecha: LocalDate) = _form.update { it.copy(fecha = fecha) }

    fun guardar() {
        val f = _form.value
        val centavos = Dinero.aCentavos(f.monto)
        val error = when {
            centavos == null -> "Escribe un monto válido mayor que 0"
            f.descripcion.isBlank() -> "Escribe una descripción"
            f.categoriaId == null -> "Elige una categoría"
            else -> null
        }
        if (error != null) {
            _form.update { it.copy(error = error) }
            return
        }
        viewModelScope.launch {
            repo.agregarMovimiento(
                Movimiento(
                    tipo = f.tipo,
                    montoCentavos = centavos!!,
                    descripcion = f.descripcion.trim(),
                    fecha = f.fecha.toEpochDay(),
                    categoriaId = f.categoriaId
                )
            )
            _form.update { it.copy(guardado = true) }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                NuevoMovimientoViewModel((this[APPLICATION_KEY] as GastosApp).repositorio)
            }
        }
    }
}
