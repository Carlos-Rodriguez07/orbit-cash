package kinox.orbitcash.ui.movimiento

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kinox.orbitcash.data.entity.TipoMovimiento
import kinox.orbitcash.ui.components.AccionDeFormulario
import kinox.orbitcash.ui.components.BotonSecundario
import kinox.orbitcash.ui.components.Campo
import kinox.orbitcash.ui.components.CampoTexto
import kinox.orbitcash.ui.components.DialogoApp
import kinox.orbitcash.ui.components.DialogoFecha
import kinox.orbitcash.ui.components.ErrorDeCampo
import kinox.orbitcash.ui.components.FormularioApp
import kinox.orbitcash.ui.components.MensajeError
import kinox.orbitcash.ui.components.Opciones
import kinox.orbitcash.ui.components.SelectorCategoria
import kinox.orbitcash.ui.components.TecladoNumerico
import kinox.orbitcash.ui.components.en
import kinox.orbitcash.ui.components.enTexto
import kinox.orbitcash.ui.components.general
import kinox.orbitcash.ui.theme.EstilosTexto
import kinox.orbitcash.ui.theme.LocalTokens
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val formatoCorto = DateTimeFormatter.ofPattern("d MMM", Locale("es"))
private val formatoCortoConDia = DateTimeFormatter.ofPattern("EEE d MMM", Locale("es"))

/** "Hoy, 22 dic", "Ayer, 21 dic" o "Vie 18 dic" */
internal fun fechaCorta(fecha: LocalDate, hoy: LocalDate): String {
    val corta = fecha.format(formatoCorto).replace(".", "")
    return when (fecha) {
        hoy -> "Hoy, $corta"
        hoy.minusDays(1) -> "Ayer, $corta"
        else -> fecha.format(formatoCortoConDia).replace(".", "").replaceFirstChar { it.uppercase() }
    }
}

/** El monto que se va escribiendo con el teclado numérico. */
@Composable
private fun MontoEscrito(monto: String, error: String?) {
    val t = LocalTokens.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        BasicText(
            if (monto.isEmpty()) "$0" else "$$monto",
            style = EstilosTexto.montoGrande.copy(
                color = if (monto.isEmpty()) t.sobreLuz.copy(alpha = 0.72f) else t.textoPrincipal,
                textAlign = TextAlign.Center
            ),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = 44.sp),
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "Monto: ${monto.ifEmpty { "0" }}" }
        )
        if (error != null) ErrorDeCampo(error)
    }
}

@Composable
fun NuevoMovimientoScreen(
    onVolver: () -> Unit,
    onEliminar: (Long) -> Unit,
    vm: NuevoMovimientoViewModel = viewModel(factory = NuevoMovimientoViewModel.Factory)
) {
    val form by vm.form.collectAsStateWithLifecycle()
    val categorias by vm.categorias.collectAsStateWithLifecycle()
    // Registrar usa el teclado grande; al editar se corrige el monto con el del sistema.
    val conTecladoPropio = !vm.esEdicion
    var eligiendoFecha by rememberSaveable { mutableStateOf(false) }
    var describiendo by rememberSaveable { mutableStateOf(false) }
    val nombre = if (form.tipo == TipoMovimiento.INGRESO) "ingreso" else "gasto"

    LaunchedEffect(form.guardado) {
        if (form.guardado) onVolver()
    }

    FormularioApp(
        titulo = (if (vm.esEdicion) "Editar " else "Nuevo ") + nombre,
        onVolver = onVolver,
        onGuardar = vm::guardar,
        guardarHabilitado = !form.cargando && !form.guardando,
        // Con el teclado grande el alto es justo: así caben tres filas de categorías.
        separacion = if (conTecladoPropio) 10.dp else 16.dp,
        sobreGuardar = {
            if (conTecladoPropio) {
                Column(
                    Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BotonSecundario(
                            fechaCorta(form.fecha, LocalDate.now()), { eligiendoFecha = true }, Modifier.weight(1f),
                            icono = Icons.Outlined.CalendarToday
                        )
                        BotonSecundario(
                            form.descripcion.ifBlank { "Descripción" }, { describiendo = true }, Modifier.weight(1f),
                            icono = Icons.Outlined.Edit
                        )
                    }
                    TecladoNumerico(onTecla = vm::presionarTecla, onBorrar = vm::borrarTecla)
                }
            } else {
                vm.idParaEliminar?.takeUnless { form.cargando }?.let { id ->
                    AccionDeFormulario("Eliminar $nombre", Icons.Outlined.DeleteOutline) { onEliminar(id) }
                }
            }
        }
    ) {
        if (conTecladoPropio) {
            MontoEscrito(form.monto, form.error.en(Campo.MONTO))
        } else {
            CampoTexto(
                form.monto, vm::cambiarMonto, "Monto",
                prefijo = "$", teclado = KeyboardType.Decimal, error = form.error.en(Campo.MONTO)
            )
        }

        Opciones(
            valores = listOf(TipoMovimiento.GASTO, TipoMovimiento.INGRESO),
            elegido = form.tipo,
            texto = { if (it == TipoMovimiento.INGRESO) "Ingreso" else "Gasto" },
            onElegir = vm::cambiarTipo
        )

        SelectorCategoria(
            categorias, form.categoriaId, vm::cambiarCategoria, vm::crearCategoria,
            error = form.error.en(Campo.CATEGORIA), conEtiqueta = !conTecladoPropio
        )

        if (!conTecladoPropio) {
            CampoTexto(
                form.descripcion, vm::cambiarDescripcion, "Descripción (opcional)",
                placeholder = "Ej. Almuerzo, pasaje, salario…"
            )
            BotonSecundario(
                "${form.fecha.enTexto()} ${form.fecha.year}", { eligiendoFecha = true }, Modifier.fillMaxWidth(),
                icono = Icons.Outlined.CalendarToday
            )
        }

        form.error.general?.let { MensajeError(it) }
    }

    if (eligiendoFecha) {
        DialogoFecha(
            inicial = form.fecha,
            onElegir = { vm.cambiarFecha(it); eligiendoFecha = false },
            onCancelar = { eligiendoFecha = false }
        )
    }

    if (describiendo) {
        var texto by rememberSaveable { mutableStateOf(form.descripcion) }
        DialogoApp(
            titulo = "Descripción",
            textoConfirmar = "Listo",
            onConfirmar = { vm.cambiarDescripcion(texto); describiendo = false },
            onCancelar = { describiendo = false }
        ) {
            CampoTexto(texto, { texto = it }, "Opcional", placeholder = "Ej. Almuerzo, pasaje, salario…")
        }
    }
}
