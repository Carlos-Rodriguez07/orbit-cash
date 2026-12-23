package kinox.orbitcash.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import kinox.orbitcash.ui.theme.EstilosTexto
import kinox.orbitcash.ui.theme.LocalTokens

private val FormaCapsula = RoundedCornerShape(percent = 50)
private val FormaCampo = RoundedCornerShape(16.dp)
private val FormaDialogo = RoundedCornerShape(28.dp)
private const val ESCALA_PRESIONADO = 0.97f

@Composable
private fun Modifier.escalaAlPresionar(interaccion: MutableInteractionSource): Modifier {
    val presionado by interaccion.collectIsPressedAsState()
    val escala by animateFloatAsState(
        targetValue = if (presionado) ESCALA_PRESIONADO else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "presion"
    )
    return graphicsLayer {
        scaleX = escala
        scaleY = escala
    }
}

@Composable
private fun ContenidoBoton(texto: String, icono: ImageVector?, color: Color, estilo: TextStyle = EstilosTexto.boton) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icono != null) Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Text(texto, style = estilo, color = color, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis, maxLines = 2)
    }
}

/** Acción principal. Con [compacto] es más baja, para ir dentro de una tarjeta o un diálogo. */
@Composable
fun BotonPrincipal(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
    habilitado: Boolean = true,
    compacto: Boolean = false,
    /** Para confirmar que algo se borra. */
    borra: Boolean = false
) {
    val t = LocalTokens.current
    val sobre = if (borra) t.sobreAlerta else t.sobreAcento
    val interaccion = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .escalaAlPresionar(interaccion)
            .graphicsLayer { alpha = if (habilitado) 1f else 0.5f }
            .clip(FormaCapsula)
            .background(if (borra) t.alerta else t.acentoRelleno)
            .clickable(
                interactionSource = interaccion,
                indication = ripple(color = sobre),
                enabled = habilitado,
                role = Role.Button,
                onClick = onClick
            )
            .heightIn(min = if (compacto) 44.dp else 54.dp)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        ContenidoBoton(
            texto, icono, sobre,
            if (compacto) EstilosTexto.boton else EstilosTexto.boton.copy(fontSize = EstilosTexto.cuerpo.fontSize)
        )
    }
}

@Composable
fun BotonSecundario(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
    /** Con el borde y el texto en el color de acento. */
    destacado: Boolean = false
) {
    val t = LocalTokens.current
    val interaccion = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .escalaAlPresionar(interaccion)
            .clip(FormaCapsula)
            .background(t.superficiePlana)
            .border(1.dp, if (destacado) t.acento else t.bordeFuerte, FormaCapsula)
            .clickable(
                interactionSource = interaccion,
                indication = ripple(color = t.textoPrincipal),
                role = Role.Button,
                onClick = onClick
            )
            .heightIn(min = 44.dp)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        ContenidoBoton(texto, icono, if (destacado) t.acento else t.textoPrincipal)
    }
}

/** Acción sin relleno: "Cancelar", "Retirar", "Ocultar deuda"… */
@Composable
fun BotonTexto(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = LocalTokens.current.acento,
    icono: ImageVector? = null
) {
    Box(
        modifier
            .clip(FormaCapsula)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        ContenidoBoton(texto, icono, color)
    }
}

/** Opción de un grupo: en una fila, con peso para que todas midan lo mismo. */
@Composable
fun ChipSeleccion(
    seleccionado: Boolean,
    onClick: () -> Unit,
    texto: String,
    modifier: Modifier = Modifier
) {
    val t = LocalTokens.current
    val interaccion = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .escalaAlPresionar(interaccion)
            .clip(FormaCapsula)
            .background(if (seleccionado) t.seleccion else t.superficiePlana)
            .border(1.dp, if (seleccionado) t.acento else t.bordePlano, FormaCapsula)
            .selectable(
                selected = seleccionado,
                interactionSource = interaccion,
                indication = ripple(color = t.acento),
                role = Role.RadioButton,
                onClick = onClick
            )
            .heightIn(min = 44.dp)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        ContenidoBoton(texto, null, if (seleccionado) t.acento else t.textoPrincipal)
    }
}

/** Opciones en una cuadrícula de [columnas] iguales. */
@Composable
fun <T> Opciones(
    valores: List<T>,
    elegido: T?,
    texto: (T) -> String,
    onElegir: (T) -> Unit,
    columnas: Int = 2
) {
    Rejilla(valores, columnas) { valor, modificador ->
        ChipSeleccion(valor == elegido, { onElegir(valor) }, texto(valor), modificador)
    }
}

/** Cuadrícula de celdas del mismo ancho, para pocos elementos. */
@Composable
internal fun <T> Rejilla(
    elementos: List<T>,
    columnas: Int,
    separacion: Dp = 8.dp,
    celda: @Composable (T, Modifier) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(separacion)) {
        elementos.chunked(columnas).forEach { fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(separacion)) {
                fila.forEach { celda(it, Modifier.weight(1f)) }
                repeat(columnas - fila.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
fun EtiquetaCampo(texto: String) {
    Text(
        texto,
        style = EstilosTexto.detalle.copy(fontWeight = FontWeight.Medium),
        color = LocalTokens.current.sobreLuz
    )
}

/** Un error que no es de un campo en particular. */
@Composable
fun MensajeError(texto: String, modifier: Modifier = Modifier) {
    val t = LocalTokens.current
    Row(
        modifier
            .fillMaxWidth()
            .background(t.superficiePlana, FormaCampo)
            .border(1.dp, t.alerta, FormaCampo)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = t.alerta, modifier = Modifier.size(20.dp))
        Text(texto, style = EstilosTexto.detalle.copy(fontWeight = FontWeight.Medium), color = t.textoPrincipal)
    }
}

/** Qué corregir, debajo del campo al que se refiere. Un lector de pantalla lo anuncia al aparecer. */
@Composable
fun ErrorDeCampo(texto: String) {
    val t = LocalTokens.current
    Row(
        Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = t.alerta, modifier = Modifier.size(18.dp))
        Text(texto, style = EstilosTexto.detalle.copy(fontWeight = FontWeight.Medium), color = t.alerta)
    }
}

/** Monto grande sobre una línea, para cuando es lo único que se pregunta. */
@Composable
fun CampoMonto(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier
) {
    val t = LocalTokens.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        EtiquetaCampo(etiqueta)
        Row(
            Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(t.acento, Offset(0f, size.height - 2.dp.toPx()), Size(size.width, 2.dp.toPx()))
                }
                .padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("$", style = EstilosTexto.montoGrande, color = t.textoPrincipal)
            BasicTextField(
                value = valor,
                onValueChange = onCambio,
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = etiqueta },
                textStyle = EstilosTexto.montoGrande.copy(color = t.textoPrincipal),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                cursorBrush = SolidColor(t.acento),
                decorationBox = { campo ->
                    if (valor.isEmpty()) {
                        Text("0.00", style = EstilosTexto.montoGrande, color = t.textoSecundario.copy(alpha = 0.5f))
                    }
                    campo()
                }
            )
        }
    }
}

/** La etiqueta siempre va encima del campo, nunca dentro. */
@Composable
fun CampoTexto(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    prefijo: String? = null,
    sufijo: String? = null,
    teclado: KeyboardType = KeyboardType.Text,
    ayuda: String? = null,
    error: String? = null
) {
    val t = LocalTokens.current
    val interaccion = remember { MutableInteractionSource() }
    val enfocado by interaccion.collectIsFocusedAsState()
    val aLaVista = remember { BringIntoViewRequester() }
    // "Guardar" queda abajo y el campo que falta puede haber quedado arriba, fuera de la pantalla.
    LaunchedEffect(error) { if (error != null) aLaVista.bringIntoView() }
    val borde = when {
        error != null -> t.alerta
        enfocado -> t.acento
        else -> t.bordeFuerte
    }
    Column(modifier.bringIntoViewRequester(aLaVista), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        EtiquetaCampo(etiqueta)
        BasicTextField(
            value = valor,
            onValueChange = onCambio,
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = etiqueta
                    if (error != null) error(error)
                },
            textStyle = EstilosTexto.cuerpo.copy(color = t.textoPrincipal),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = teclado),
            cursorBrush = SolidColor(t.acento),
            interactionSource = interaccion,
            decorationBox = { campo ->
                Row(
                    Modifier
                        .background(t.superficiePlana, FormaCampo)
                        .border(1.dp, borde, FormaCampo)
                        .heightIn(min = 56.dp)
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (prefijo != null) Text(prefijo, style = EstilosTexto.cuerpo, color = t.textoSecundario)
                    Box(Modifier.weight(1f)) {
                        val muestra = placeholder ?: "0.00".takeIf { prefijo == "$" }
                        if (valor.isEmpty() && muestra != null) {
                            Text(
                                muestra, style = EstilosTexto.cuerpo, color = t.textoSecundario,
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                        campo()
                    }
                    if (sufijo != null) Text(sufijo, style = EstilosTexto.cuerpo, color = t.textoSecundario)
                }
            }
        )
        if (error != null) {
            ErrorDeCampo(error)
        } else if (ayuda != null) {
            Text(ayuda, style = EstilosTexto.detalle, color = t.sobreLuz)
        }
    }
}

/** Monto con números tabulares para que las cifras se alineen entre filas. */
@Composable
fun TextoMonto(
    texto: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    estilo: TextStyle = EstilosTexto.montoLista,
    peso: FontWeight? = null
) {
    val tono = if (color.isSpecified) color else LocalTokens.current.textoPrincipal
    var medido by remember { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        if (LocalCifrasOcultas.current) ocultarCifras(texto) else texto,
        modifier = modifier.conConteo(tono, { medido }),
        onTextLayout = { medido = it },
        color = tono,
        style = estilo,
        fontWeight = peso
    )
}

/** Ventana para confirmar o completar algo. Sin [onCancelar] es un aviso: solo se cierra. */
@Composable
fun DialogoApp(
    titulo: String,
    textoConfirmar: String,
    onConfirmar: () -> Unit,
    onCancelar: (() -> Unit)?,
    confirmarHabilitado: Boolean = true,
    /** Lo que se confirma borra algo: el botón va en el color de alerta. */
    borra: Boolean = false,
    contenido: @Composable ColumnScope.() -> Unit
) {
    val t = LocalTokens.current
    Dialog(
        onDismissRequest = onCancelar ?: onConfirmar,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val ventana = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { ventana?.setDimAmount(t.velo) }
        ContenidoDialogo(titulo, textoConfirmar, onConfirmar, onCancelar, confirmarHabilitado, borra, contenido)
    }
}

@Composable
private fun ContenidoDialogo(
    titulo: String,
    textoConfirmar: String,
    onConfirmar: () -> Unit,
    onCancelar: (() -> Unit)?,
    confirmarHabilitado: Boolean,
    borra: Boolean,
    contenido: @Composable ColumnScope.() -> Unit
) {
    val t = LocalTokens.current
    Column(
        Modifier
            .padding(20.dp)
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .clip(FormaDialogo)
            .background(t.superficieElevada)
            .border(1.dp, t.bordeFuerte, FormaDialogo)
            .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        CompositionLocalProvider(LocalContentColor provides t.textoPrincipal) {
            Text(titulo, style = EstilosTexto.tituloDialogo)
            // Con el teclado abierto puede no caber todo: se desplaza y los botones quedan a la vista.
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                content = contenido
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onCancelar != null) BotonTexto("Cancelar", onCancelar, color = t.textoSecundario)
                BotonPrincipal(textoConfirmar, onConfirmar, habilitado = confirmarHabilitado, compacto = true, borra = borra)
            }
        }
    }
}

/** El texto de un diálogo. */
@Composable
fun TextoDialogo(texto: String) {
    Text(texto, style = EstilosTexto.cuerpo.copy(fontWeight = FontWeight.Normal), color = LocalTokens.current.sobreLuz)
}

// ---------- Previews ----------

@PreviewLightDark
@Composable
private fun PreviewBotones() = VistaPrevia {
    BotonPrincipal("Guardar", {}, Modifier.fillMaxWidth())
    BotonSecundario("Deudas", {}, Modifier.fillMaxWidth(), icono = Icons.Outlined.CreditCard)
}

@PreviewLightDark
@Composable
private fun PreviewChips() = VistaPrevia {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ChipSeleccion(true, {}, "Gasto", Modifier.weight(1f))
        ChipSeleccion(false, {}, "Ingreso", Modifier.weight(1f))
    }
}

@PreviewLightDark
@Composable
private fun PreviewCampo() = VistaPrevia {
    var valor by remember { mutableStateOf("125.00") }
    CampoTexto(valor, { valor = it }, "Monto", prefijo = "$", teclado = KeyboardType.Decimal, error = "Escribe un monto válido")
}

@PreviewLightDark
@Composable
private fun PreviewCampoMonto() = VistaPrevia {
    var valor by remember { mutableStateOf("") }
    CampoMonto(valor, { valor = it }, "Monto")
    MensajeError("Escribe un monto válido")
}

@PreviewLightDark
@Composable
private fun PreviewDialogo() = VistaPrevia {
    ContenidoDialogo("¿Quitar pago?", "Eliminar", {}, {}, true, borra = true) {
        TextoDialogo("Esta acción no se puede deshacer.")
    }
}
