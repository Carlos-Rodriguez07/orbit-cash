package kinox.orbitcash.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kinox.orbitcash.data.AppDatabase
import kinox.orbitcash.data.entity.Categoria
import kinox.orbitcash.data.entity.TipoMovimiento
import kinox.orbitcash.ui.theme.EstilosTexto
import kinox.orbitcash.ui.theme.LocalTokens

private const val LARGO_MAXIMO_NOMBRE = 24

/** Todas las categorías a la vista y, al final, la opción de crear una, que queda elegida al guardarla. */
@Composable
fun SelectorCategoria(
    categorias: List<Categoria>,
    seleccionadaId: Long?,
    onSeleccionar: (Long) -> Unit,
    onCrear: (nombre: String, icono: String) -> Unit,
    error: String? = null,
    conEtiqueta: Boolean = true
) {
    var creando by rememberSaveable { mutableStateOf(false) }
    // La última celda, sin categoría, es "Nueva".
    val celdas: List<Categoria?> = categorias + null

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (conEtiqueta) EtiquetaCampo("Categoría")
        if (error != null) ErrorDeCampo(error)
        Rejilla(celdas, columnas = 3) { categoria, modificador ->
            if (categoria == null) {
                CeldaCategoria("Nueva", Icons.Outlined.Add, null, modificador) { creando = true }
            } else {
                CeldaCategoria(
                    categoria.nombre,
                    visualDeCategoria(categoria.nombre, categoria.icono).icono,
                    seleccionadaId == categoria.id,
                    modificador
                ) { onSeleccionar(categoria.id) }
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

/** Con [seleccionada] null no es una opción sino un botón. */
@Composable
private fun CeldaCategoria(
    nombre: String,
    icono: ImageVector,
    seleccionada: Boolean?,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val t = LocalTokens.current
    val color = if (seleccionada == true) t.acento else t.textoPrincipal
    Column(
        modifier
            .celda(seleccionada == true)
            .then(
                if (seleccionada == null) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier.selectable(selected = seleccionada, role = Role.RadioButton, onClick = onClick)
                }
            )
            .height(58.dp)
            .padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
    ) {
        Icon(
            icono, contentDescription = null, modifier = Modifier.size(20.dp),
            tint = if (seleccionada == true) t.acento else t.icono
        )
        BasicText(
            nombre,
            style = EstilosTexto.detalle.copy(color = color, fontWeight = FontWeight.Medium),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 13.sp)
        )
    }
}

private val FormaCelda = RoundedCornerShape(16.dp)

@Composable
private fun Modifier.celda(seleccionada: Boolean): Modifier {
    val t = LocalTokens.current
    return clip(FormaCelda)
        .background(if (seleccionada) t.seleccion else t.superficiePlana)
        .border(1.dp, if (seleccionada) t.acento else t.bordePlano, FormaCelda)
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

    DialogoApp(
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
            error = if (repetido) "Ya existe una categoría con ese nombre" else null
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            EtiquetaCampo("Ícono")
            RejillaIconos(seleccionado = icono, onSeleccionar = { icono = it }, altoMaximo = 224.dp)
        }
    }
}

/** Con [altoMaximo] se desplaza por dentro, para caber en un diálogo. */
@Composable
internal fun RejillaIconos(seleccionado: String, onSeleccionar: (String) -> Unit, altoMaximo: Dp? = null) {
    Box(
        if (altoMaximo == null) Modifier else Modifier.heightIn(max = altoMaximo).verticalScroll(rememberScrollState())
    ) {
        Rejilla(BibliotecaIconos, columnas = 6) { opcion, modificador ->
            CeldaIcono(opcion, opcion.clave == seleccionado, modificador) { onSeleccionar(opcion.clave) }
        }
    }
}

@Composable
private fun CeldaIcono(opcion: IconoBiblioteca, seleccionada: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val t = LocalTokens.current
    Box(
        modifier = modifier
            .celda(seleccionada)
            .selectable(selected = seleccionada, role = Role.RadioButton, onClick = onClick)
            .height(50.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(opcion.vector, contentDescription = opcion.descripcion, tint = if (seleccionada) t.acento else t.icono)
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
