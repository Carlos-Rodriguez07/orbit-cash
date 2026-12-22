package com.carlos.gastosquincena.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import com.carlos.gastosquincena.ui.theme.EstilosTexto
import com.carlos.gastosquincena.ui.theme.LocalTokens

private val FormaCapsula = RoundedCornerShape(percent = 50)
private val FormaCampo = RoundedCornerShape(16.dp)
private const val ESCALA_PRESIONADO = 0.97f
private const val ALFA_SELECCION = 0.15f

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
private fun ContenidoBoton(texto: String, icono: ImageVector?, color: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icono != null) Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Text(texto, style = EstilosTexto.boton, color = color, textAlign = TextAlign.Center)
    }
}

/** Acción principal de la pantalla; solo debe haber uno por pantalla. */
@Composable
fun BotonPrincipal(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
    habilitado: Boolean = true
) {
    val t = LocalTokens.current
    val interaccion = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .escalaAlPresionar(interaccion)
            .graphicsLayer { alpha = if (habilitado) 1f else 0.5f }
            .clip(FormaCapsula)
            .background(t.acento)
            .clickable(
                interactionSource = interaccion,
                indication = ripple(color = t.sobreAcento),
                enabled = habilitado,
                role = Role.Button,
                onClick = onClick
            )
            .heightIn(min = 52.dp)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        ContenidoBoton(texto, icono, t.sobreAcento)
    }
}

@Composable
fun BotonSecundario(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
    habilitado: Boolean = true
) {
    val t = LocalTokens.current
    val interaccion = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .escalaAlPresionar(interaccion)
            .graphicsLayer { alpha = if (habilitado) 1f else 0.5f }
            .clip(FormaCapsula)
            .background(t.superficiePlana)
            .border(1.dp, t.bordePlano, FormaCapsula)
            .clickable(
                interactionSource = interaccion,
                indication = ripple(color = t.textoPrincipal),
                enabled = habilitado,
                role = Role.Button,
                onClick = onClick
            )
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        ContenidoBoton(texto, icono, t.textoPrincipal)
    }
}

@Composable
fun FabVidrio(
    icono: ImageVector,
    descripcion: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalTokens.current
    val interaccion = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(56.dp)
            .escalaAlPresionar(interaccion)
            .materialVidrio(CircleShape)
            .clickable(
                interactionSource = interaccion,
                indication = ripple(color = t.acento),
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(icono, contentDescription = descripcion, tint = t.acento)
    }
}

@Composable
private fun ChipBase(
    texto: String,
    activo: Boolean,
    rol: Role,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null
) {
    val t = LocalTokens.current
    val interaccion = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .escalaAlPresionar(interaccion)
            .clip(FormaCapsula)
            .background(if (activo) t.acento.copy(alpha = ALFA_SELECCION) else t.superficiePlana)
            .border(1.dp, if (activo) t.acento else t.bordePlano, FormaCapsula)
            .clickable(
                interactionSource = interaccion,
                indication = ripple(color = t.acento),
                role = rol,
                onClick = onClick
            )
            .heightIn(min = 36.dp)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        ContenidoBoton(texto, icono, if (activo) t.acento else t.textoPrincipal)
    }
}

@Composable
fun ChipSeleccion(
    seleccionado: Boolean,
    onClick: () -> Unit,
    texto: String,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null
) {
    ChipBase(texto, seleccionado, Role.RadioButton, onClick, modifier, icono)
}

/** Acción pequeña dentro de una fila: "Pagar" va destacada y "Ocultar" no. */
@Composable
fun ChipAccion(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    destacado: Boolean = true,
    icono: ImageVector? = null
) {
    ChipBase(texto, activo = destacado, rol = Role.Button, onClick = onClick, modifier = modifier, icono = icono)
}

@Composable
fun EtiquetaCampo(texto: String) {
    Text(texto, style = EstilosTexto.detalle, color = LocalTokens.current.textoSecundario)
}

/** Va sobre una superficie plana para que el color de gasto mantenga el contraste en ambos modos. */
@Composable
fun MensajeError(texto: String, modifier: Modifier = Modifier) {
    SuperficiePlana(modifier.fillMaxWidth(), relleno = PaddingValues(16.dp)) {
        Text(texto, style = EstilosTexto.detalle, color = LocalTokens.current.gasto)
    }
}

/** Muestra el "$" dentro del texto centrado sin guardarlo en el valor. */
private object PrefijoDolar : VisualTransformation {
    private val mapeo = object : OffsetMapping {
        override fun originalToTransformed(offset: Int) = offset + 1
        override fun transformedToOriginal(offset: Int) = (offset - 1).coerceAtLeast(0)
    }

    override fun filter(text: AnnotatedString) = TransformedText(AnnotatedString("$") + text, mapeo)
}

/** Monto grande y centrado, como en las apps de pago. */
@Composable
fun CampoMonto(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier
) {
    val t = LocalTokens.current
    val interaccion = remember { MutableInteractionSource() }
    val enfocado by interaccion.collectIsFocusedAsState()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        EtiquetaCampo(etiqueta)
        BasicTextField(
            value = valor,
            onValueChange = onCambio,
            modifier = Modifier
                .fillMaxWidth()
                .background(t.superficiePlana, FormaCampo)
                .border(1.dp, if (enfocado) t.acento else t.bordePlano, FormaCampo)
                .padding(vertical = 20.dp)
                .semantics { contentDescription = etiqueta },
            textStyle = EstilosTexto.montoFormulario.copy(
                color = t.textoPrincipal,
                textAlign = TextAlign.Center
            ),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            visualTransformation = if (valor.isEmpty()) VisualTransformation.None else PrefijoDolar,
            cursorBrush = SolidColor(t.acento),
            interactionSource = interaccion,
            decorationBox = { campo ->
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (valor.isEmpty()) {
                        Text("$0.00", style = EstilosTexto.montoFormulario, color = t.textoSecundario)
                    }
                    campo()
                }
            }
        )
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
    ayuda: String? = null
) {
    val t = LocalTokens.current
    val interaccion = remember { MutableInteractionSource() }
    val enfocado by interaccion.collectIsFocusedAsState()
    val colores = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = Color.Transparent,
        focusedBorderColor = Color.Transparent,
        unfocusedBorderColor = Color.Transparent,
        focusedTextColor = t.textoPrincipal,
        unfocusedTextColor = t.textoPrincipal,
        cursorColor = t.acento
    )
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(etiqueta, style = EstilosTexto.detalle, color = t.textoSecundario)
        OutlinedTextField(
            value = valor,
            onValueChange = onCambio,
            modifier = Modifier
                .fillMaxWidth()
                .background(t.superficiePlana, FormaCampo)
                .border(1.dp, if (enfocado) t.acento else t.bordePlano, FormaCampo)
                .semantics { contentDescription = etiqueta },
            placeholder = placeholder?.let { { Text(it, color = t.textoSecundario) } },
            prefix = prefijo?.let { { Text(it, color = t.textoSecundario) } },
            suffix = sufijo?.let { { Text(it, color = t.textoSecundario) } },
            singleLine = true,
            textStyle = EstilosTexto.cuerpo,
            keyboardOptions = KeyboardOptions(keyboardType = teclado),
            shape = FormaCampo,
            colors = colores,
            interactionSource = interaccion
        )
        if (ayuda != null) {
            Text(ayuda, style = EstilosTexto.detalle, color = t.textoSecundario)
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
    Text(
        if (LocalCifrasOcultas.current) ocultarCifras(texto) else texto,
        modifier = modifier,
        color = if (color.isSpecified) color else LocalTokens.current.textoPrincipal,
        style = estilo,
        fontWeight = peso
    )
}

/** Monto que cambia con un fundido vertical; respeta la escala de animación del sistema. */
@Composable
fun MontoAnimado(
    texto: String,
    color: Color,
    estilo: TextStyle,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = texto,
        modifier = modifier,
        transitionSpec = {
            (fadeIn() + slideInVertically { it / 3 }) togetherWith (fadeOut() + slideOutVertically { -it / 3 })
        },
        label = "monto"
    ) { valor ->
        TextoMonto(valor, color = color, estilo = estilo)
    }
}

/**
 * Un diálogo vive en otra ventana y Haze no puede desenfocar lo que hay detrás. El relleno de vidrio
 * va sobre una base opaca para que el contenido de atrás no se mezcle con el texto.
 */
@Composable
fun DialogoVidrio(
    titulo: String,
    textoConfirmar: String,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
    confirmarHabilitado: Boolean = true,
    contenido: @Composable ColumnScope.() -> Unit
) {
    val t = LocalTokens.current
    Dialog(onDismissRequest = onCancelar) {
        val ventana = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { ventana?.setDimAmount(t.velo) }
        CompositionLocalProvider(LocalHaze provides null) {
            ContenidoDialogo(titulo, textoConfirmar, onConfirmar, onCancelar, confirmarHabilitado, contenido)
        }
    }
}

@Composable
private fun ContenidoDialogo(
    titulo: String,
    textoConfirmar: String,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
    confirmarHabilitado: Boolean,
    contenido: @Composable ColumnScope.() -> Unit
) {
    val t = LocalTokens.current
    Box(
        Modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .background(t.superficiePlana, FormaTarjeta)
    ) {
        SuperficieVidrio(Modifier.fillMaxWidth(), relleno = PaddingValues(24.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(titulo, style = EstilosTexto.tituloSeccion.copy(fontSize = EstilosTexto.cuerpo.fontSize * 1.25f))
                contenido()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    BotonSecundario("Cancelar", onCancelar)
                    BotonPrincipal(textoConfirmar, onConfirmar, habilitado = confirmarHabilitado)
                }
            }
        }
    }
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
private fun PreviewFab() = VistaPrevia {
    FabVidrio(Icons.Outlined.Add, "Agregar", {})
}

@PreviewLightDark
@Composable
private fun PreviewChips() = VistaPrevia {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ChipSeleccion(true, {}, "Gasto")
        ChipSeleccion(false, {}, "Ingreso")
        ChipAccion("Pagar", {})
    }
}

@PreviewLightDark
@Composable
private fun PreviewCampo() = VistaPrevia {
    var valor by remember { mutableStateOf("125.00") }
    CampoTexto(valor, { valor = it }, "Monto", prefijo = "$", teclado = KeyboardType.Decimal)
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
    ContenidoDialogo("¿Quitar pago?", "Eliminar", {}, {}, true) {
        Text("Esta acción no se puede deshacer.", style = EstilosTexto.cuerpo)
    }
}
