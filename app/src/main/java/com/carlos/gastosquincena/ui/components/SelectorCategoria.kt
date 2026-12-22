package com.carlos.gastosquincena.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.carlos.gastosquincena.data.AppDatabase
import com.carlos.gastosquincena.data.entity.Categoria
import com.carlos.gastosquincena.data.entity.TipoMovimiento
import com.carlos.gastosquincena.ui.theme.LocalTokens

private const val LARGO_MAXIMO_NOMBRE = 24
private const val ALFA_SELECCION_ICONO = 0.15f

/** Fila de categorías con la opción de crear una nueva, que queda seleccionada al guardarla. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SelectorCategoria(
    categorias: List<Categoria>,
    seleccionadaId: Long?,
    onSeleccionar: (Long) -> Unit,
    onCrear: (nombre: String, icono: String) -> Unit,
    /** Todas a la vista en varias filas, para elegir sin deslizar. */
    enFilas: Boolean = false
) {
    var creando by rememberSaveable { mutableStateOf(false) }
    val lista = rememberLazyListState()

    // El índice suma 1 porque "Nueva" ocupa la primera posición de la fila.
    LaunchedEffect(seleccionadaId, categorias) {
        val indice = categorias.indexOfFirst { it.id == seleccionadaId }
        if (indice >= 0 && !enFilas) lista.animateScrollToItem(indice + 1)
    }

    Column {
        EtiquetaCampo("Categoría")
        if (enFilas) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categorias.forEach { c -> ChipCategoria(c, seleccionadaId == c.id, onSeleccionar) }
                ChipNueva { creando = true }
            }
        } else {
            LazyRow(state = lista, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "nueva") { ChipNueva { creando = true } }
                items(categorias, key = { it.id }) { c -> ChipCategoria(c, seleccionadaId == c.id, onSeleccionar) }
            }
        }
    }

    if (creando) {
        DialogoNuevaCategoria(
            existentes = categorias,
            onCrear = { nombre, icono ->
                onCrear(nombre, icono)
                creando = false
            },
            onCancelar = { creando = false }
        )
    }
}

@Composable
private fun ChipNueva(onClick: () -> Unit) {
    ChipAccion("Nueva", onClick, destacado = false, icono = Icons.Outlined.Add)
}

@Composable
private fun ChipCategoria(categoria: Categoria, seleccionada: Boolean, onSeleccionar: (Long) -> Unit) {
    ChipSeleccion(
        seleccionado = seleccionada,
        onClick = { onSeleccionar(categoria.id) },
        texto = categoria.nombre,
        icono = visualDeCategoria(categoria.nombre, categoria.icono).icono
    )
}

@Composable
private fun DialogoNuevaCategoria(
    existentes: List<Categoria>,
    onCrear: (nombre: String, icono: String) -> Unit,
    onCancelar: () -> Unit
) {
    var nombre by rememberSaveable { mutableStateOf("") }
    var icono by rememberSaveable { mutableStateOf(CLAVE_ICONO_INICIAL) }
    val limpio = nombre.trim()
    // "Deudas" está reservado: los pagos de deudas buscan esa categoría por su nombre.
    val repetido = limpio.equals(AppDatabase.CATEGORIA_DEUDAS, ignoreCase = true) ||
        existentes.any { it.nombre.equals(limpio, ignoreCase = true) }

    DialogoVidrio(
        titulo = "Nueva categoría",
        textoConfirmar = "Crear",
        onConfirmar = { onCrear(limpio, icono) },
        onCancelar = onCancelar,
        confirmarHabilitado = limpio.isNotEmpty() && !repetido
    ) {
        CampoTexto(
            valor = nombre,
            onCambio = { if (it.length <= LARGO_MAXIMO_NOMBRE) nombre = it },
            etiqueta = "Nombre",
            placeholder = "Ej. Mascotas",
            ayuda = if (repetido) "Ya existe una categoría con ese nombre" else null
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            EtiquetaCampo("Ícono")
            RejillaIconos(seleccionado = icono, onSeleccionar = { icono = it })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RejillaIconos(seleccionado: String, onSeleccionar: (String) -> Unit) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 220.dp)
            .verticalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        BibliotecaIconos.forEach { opcion ->
            CeldaIcono(opcion, opcion.clave == seleccionado, onClick = { onSeleccionar(opcion.clave) })
        }
    }
}

@Composable
private fun CeldaIcono(opcion: IconoBiblioteca, seleccionada: Boolean, onClick: () -> Unit) {
    val t = LocalTokens.current
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (seleccionada) t.acento.copy(alpha = ALFA_SELECCION_ICONO) else Color.Transparent)
            .border(1.dp, if (seleccionada) t.acento else Color.Transparent, CircleShape)
            .selectable(selected = seleccionada, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            opcion.vector,
            contentDescription = opcion.descripcion,
            tint = if (seleccionada) t.acento else t.textoPrincipal
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewSelectorCategoria() = VistaPrevia {
    SelectorCategoria(
        categorias = listOf(
            Categoria(1, "Comida", TipoMovimiento.GASTO),
            Categoria(2, "Mascotas", TipoMovimiento.GASTO, "mascota")
        ),
        seleccionadaId = 2,
        onSeleccionar = {},
        onCrear = { _, _ -> }
    )
}

@PreviewLightDark
@Composable
private fun PreviewRejillaIconos() = VistaPrevia {
    RejillaIconos(seleccionado = "mascota", onSeleccionar = {})
}
