package kinox.orbitcash.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.hazeSource
import kinox.orbitcash.ui.theme.EstilosTexto
import kinox.orbitcash.ui.theme.GastosTheme
import kinox.orbitcash.ui.theme.LocalTokens

private val TamanoTituloCompacto = 20.sp
internal val MargenPantalla = 20.dp

/** Alto que ocupa la barra inferior sobre el contenido; 0 en pantallas sin barra (formularios). */
val LocalEspacioBarraInferior = compositionLocalOf { 0.dp }

/** Título sobre el fondo; con [conVidrio] se vuelve vidrio y el título se reduce. */
@Composable
fun BarraSuperior(
    titulo: String,
    onVolver: (() -> Unit)? = null,
    conVidrio: Boolean = false,
    modifier: Modifier = Modifier,
    /** Reemplaza al título, por ejemplo con un selector. */
    enLugarDelTitulo: (@Composable RowScope.() -> Unit)? = null,
    accion: @Composable () -> Unit = {}
) {
    val t = LocalTokens.current
    val progreso by animateFloatAsState(if (conVidrio) 1f else 0f, label = "barra")
    Box(modifier.fillMaxWidth()) {
        if (progreso > 0f) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = progreso }
                    .materialVidrio(RectangleShape, conSombra = false)
            )
        }
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = if (onVolver != null) 8.dp else 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onVolver != null) {
                IconButton(onClick = onVolver) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Volver",
                        tint = t.textoPrincipal
                    )
                }
            }
            if (enLugarDelTitulo != null) enLugarDelTitulo() else Text(
                titulo,
                color = t.textoPrincipal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
                style = EstilosTexto.tituloPantalla.copy(
                    fontSize = lerp(EstilosTexto.tituloPantalla.fontSize, TamanoTituloCompacto, progreso)
                )
            )
            accion()
        }
    }
}

/** Estructura común: el contenido se registra en Haze para que barra y FAB lo desenfoquen. */
@Composable
fun PantallaApp(
    titulo: String,
    onVolver: (() -> Unit)? = null,
    conVidrio: Boolean = false,
    enLugarDelTitulo: (@Composable RowScope.() -> Unit)? = null,
    accion: @Composable () -> Unit = {},
    fab: (@Composable () -> Unit)? = null,
    avisoInferior: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    val t = LocalTokens.current
    val haze = LocalHaze.current
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = t.textoPrincipal,
        topBar = { BarraSuperior(titulo, onVolver, conVidrio, enLugarDelTitulo = enLugarDelTitulo, accion = accion) },
        floatingActionButton = {
            // Sin FAB no se emite nada: un hueco vacío empujaría hacia arriba el aviso inferior.
            if (fab != null) Box(Modifier.padding(bottom = LocalEspacioBarraInferior.current)) { fab() }
        },
        snackbarHost = {
            Box(Modifier.padding(bottom = LocalEspacioBarraInferior.current)) { avisoInferior() }
        }
    ) { relleno ->
        Box(
            Modifier
                .fillMaxSize()
                .then(if (haze != null) Modifier.hazeSource(haze) else Modifier)
        ) {
            content(relleno)
        }
    }
}

/** Relleno de las listas: margen de 20dp y 96dp al final para que el FAB no tape contenido. */
@Composable
fun rellenoLista(relleno: PaddingValues): PaddingValues {
    val direccion = LocalLayoutDirection.current
    return PaddingValues(
        start = relleno.calculateStartPadding(direccion) + MargenPantalla,
        end = relleno.calculateEndPadding(direccion) + MargenPantalla,
        top = relleno.calculateTopPadding(),
        // Con barra no hay FAB propio: basta su espacio. Sin barra se deja lugar para el FAB.
        bottom = relleno.calculateBottomPadding() + LocalEspacioBarraInferior.current.let { barra ->
            if (barra > 0.dp) barra + 16.dp else 96.dp
        }
    )
}

/** Indica si la lista ya se movió, para pasar la barra a vidrio. */
@Composable
fun LazyListState.estaDesplazada(): Boolean {
    val desplazada by remember(this) {
        derivedStateOf { firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > 0 }
    }
    return desplazada
}

/** Formulario de campos planos con "Guardar" fijo abajo, siempre por encima del teclado. */
@Composable
fun FormularioApp(
    titulo: String,
    onVolver: () -> Unit,
    onGuardar: () -> Unit,
    guardarHabilitado: Boolean = true,
    /** Queda fijo encima de "Guardar", por ejemplo un teclado numérico. */
    sobreGuardar: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    val desplazamiento = rememberScrollState()
    val desplazado by remember { derivedStateOf { desplazamiento.value > 0 } }
    PantallaApp(titulo, onVolver, conVidrio = desplazado) { relleno ->
        Column(
            Modifier
                .fillMaxSize()
                .consumeWindowInsets(relleno)
                .imePadding()
                .padding(bottom = relleno.calculateBottomPadding())
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(desplazamiento)
                    .padding(
                        start = MargenPantalla,
                        end = MargenPantalla,
                        top = relleno.calculateTopPadding() + 8.dp,
                        bottom = 16.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                content = content
            )
            sobreGuardar()
            BotonPrincipal(
                "Guardar",
                onGuardar,
                modifier = Modifier
                    .padding(start = MargenPantalla, end = MargenPantalla, bottom = 12.dp)
                    .fillMaxWidth(),
                habilitado = guardarHabilitado
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewFormulario() {
    GastosTheme {
        RaizApp {
            FormularioApp("Nueva deuda", {}, {}) {
                CampoTexto("", {}, "Nombre", placeholder = "Ej. Tarjeta BAC")
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewBarraSinVidrio() = VistaPrevia {
    BarraSuperior("Mis gastos")
}

@PreviewLightDark
@Composable
private fun PreviewBarraConVidrio() = VistaPrevia {
    BarraSuperior("Deudas", onVolver = {}, conVidrio = true)
}
