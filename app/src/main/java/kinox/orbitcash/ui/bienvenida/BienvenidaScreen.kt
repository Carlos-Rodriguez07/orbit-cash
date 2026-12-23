package kinox.orbitcash.ui.bienvenida

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kinox.orbitcash.domain.Dinero
import kinox.orbitcash.ui.components.BotonPrincipal
import kinox.orbitcash.ui.components.BotonTexto
import kinox.orbitcash.ui.components.CampoMonto
import kinox.orbitcash.ui.components.CampoTexto
import kinox.orbitcash.ui.components.FilaInterruptor
import kinox.orbitcash.ui.components.LogoOrbitCash
import kinox.orbitcash.ui.components.Opciones
import kinox.orbitcash.ui.components.RaizApp
import kinox.orbitcash.ui.components.rememberPedirPermisoAvisos
import kinox.orbitcash.ui.mas.CamposPeriodo
import kinox.orbitcash.ui.theme.EstilosTexto
import kinox.orbitcash.ui.theme.GastosTheme
import kinox.orbitcash.ui.theme.LocalTokens

/** Los pasos del primer uso. Al repasar el tutorial solo salen la portada y el periodo. */
@Composable
fun BienvenidaScreen(
    onTerminar: () -> Unit,
    vm: BienvenidaViewModel = viewModel(factory = BienvenidaViewModel.Factory)
) {
    val estado by vm.estado.collectAsStateWithLifecycle()

    LaunchedEffect(estado.terminado) {
        if (estado.terminado) onTerminar()
    }
    BackHandler(enabled = estado.paso != Paso.PORTADA) { vm.retroceder() }

    AnimatedContent(
        estado.paso,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "paso"
    ) { paso ->
        // La portada no cuenta como paso.
        val numero = estado.pasos.indexOf(paso)
        val total = estado.pasos.size - 1
        when (paso) {
            Paso.PORTADA -> PasoBienvenida(
                "Empezar", onContinuar = vm::continuar, onSaltar = vm::terminar, centrado = true
            ) { Portada() }
            Paso.PERIODO -> PasoBienvenida(
                if (estado.repaso) "Listo" else "Continuar",
                onContinuar = vm::continuar,
                onSaltar = vm::saltarPeriodo,
                onVolver = vm::retroceder,
                numero = numero,
                total = total,
                continuarHabilitado = !estado.guardando && estado.periodo.tipo != null
            ) {
                TituloPaso("Tus días de pago")
                CamposPeriodo(estado.periodo, vm::cambiarPeriodo)
            }
            Paso.INGRESO -> PasoBienvenida(
                "Continuar",
                onContinuar = vm::continuar,
                onSaltar = vm::saltarIngreso,
                onVolver = vm::retroceder,
                numero = numero,
                total = total,
                continuarHabilitado = Dinero.aCentavos(estado.ingreso) != null
            ) {
                TituloPaso("¿Cuánto recibes normalmente?")
                Explicacion("Se anota como tu ingreso de ${estado.periodo.tipo?.este ?: "este periodo"}. Lo puedes cambiar después.")
                CampoMonto(estado.ingreso, vm::cambiarIngreso, "Ingreso", Modifier.padding(top = 16.dp))
            }
            Paso.PAGO_FIJO -> PasoBienvenida(
                "Terminar",
                onContinuar = vm::continuar,
                onSaltar = vm::saltarPagoFijo,
                onVolver = vm::retroceder,
                numero = numero,
                total = total,
                continuarHabilitado = !estado.guardando && estado.pagoFijo.esValido
            ) {
                TituloPaso("Tu primer pago fijo")
                Explicacion("Algo que pagas todos los meses. Si prefieres, sáltalo y agrégalo después.")
                CamposPagoFijo(estado.pagoFijo, vm::cambiarPagoFijo)
            }
        }
    }
}

private val EjemplosDePago = listOf("Luz", "Agua", "Internet", "Alquiler")

@Composable
private fun CamposPagoFijo(pago: PagoFijoInicial, onCambio: (PagoFijoInicial) -> Unit) {
    // Si no da permiso se deja apagado: un aviso que no llega es peor que ninguno.
    val pedirPermiso = rememberPedirPermisoAvisos { concedido -> onCambio(pago.copy(avisar = concedido)) }
    CampoTexto(pago.nombre, { onCambio(pago.copy(nombre = it)) }, "Nombre", placeholder = "Ej. Luz")
    Opciones(EjemplosDePago, pago.nombre, { it }, { onCambio(pago.copy(nombre = it)) }, columnas = EjemplosDePago.size)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CampoTexto(
            pago.monto, { onCambio(pago.copy(monto = it)) }, "Monto", Modifier.weight(1f),
            prefijo = "$", teclado = KeyboardType.Decimal
        )
        CampoTexto(
            pago.dia, { texto -> onCambio(pago.copy(dia = texto.filter { it in '0'..'9' }.take(2))) },
            "Vence el día", Modifier.weight(1f), placeholder = "1–31", teclado = KeyboardType.Number
        )
    }
    FilaInterruptor("Avisarme antes de que venza", "Con una notificación el día anterior.", pago.avisar) { activar ->
        if (activar) pedirPermiso() else onCambio(pago.copy(avisar = false))
    }
}

@Composable
private fun TituloPaso(texto: String) {
    Text(texto, style = EstilosTexto.tituloPantalla, color = LocalTokens.current.textoPrincipal)
}

@Composable
private fun Explicacion(texto: String) {
    Text(texto, style = EstilosTexto.etiqueta.copy(fontWeight = FontWeight.Normal), color = LocalTokens.current.sobreLuz)
}

/** Un paso: volver, avance y "Saltar" arriba; el contenido en medio y el botón principal abajo. */
@Composable
internal fun PasoBienvenida(
    textoContinuar: String,
    onContinuar: () -> Unit,
    onSaltar: () -> Unit,
    onVolver: (() -> Unit)? = null,
    numero: Int = 0,
    total: Int = 0,
    continuarHabilitado: Boolean = true,
    centrado: Boolean = false,
    contenido: @Composable ColumnScope.() -> Unit
) {
    val t = LocalTokens.current
    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
    ) {
        Box(Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
            if (onVolver != null) {
                IconButton(onVolver, Modifier.align(Alignment.CenterStart).offset(x = (-12).dp)) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Volver", tint = t.textoPrincipal)
                }
            }
            if (total > 1) Avance(numero, total, Modifier.align(Alignment.Center))
            BotonTexto("Saltar", onSaltar, Modifier.align(Alignment.CenterEnd).offset(x = 12.dp), color = t.sobreLuz)
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, if (centrado) Alignment.CenterVertically else Alignment.Top),
            content = contenido
        )
        BotonPrincipal(textoContinuar, onContinuar, Modifier.fillMaxWidth(), habilitado = continuarHabilitado)
    }
}

/** "Paso 2 de 3" con una barrita por paso. */
@Composable
private fun Avance(numero: Int, total: Int, modifier: Modifier) {
    val t = LocalTokens.current
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            "Paso $numero de $total",
            style = EstilosTexto.detalle.copy(fontWeight = FontWeight.Medium),
            color = t.sobreLuz
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(total) { i ->
                Box(Modifier.size(28.dp, 4.dp).background(if (i < numero) t.avance else t.pista, CircleShape))
            }
        }
    }
}

@Composable
internal fun Portada() {
    val t = LocalTokens.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LogoOrbitCash(Modifier.size(136.dp))
        Text("OrbitCash", style = EstilosTexto.montoHero, color = t.textoPrincipal)
        Text(
            "Gestiona tu órbita de gastos",
            style = EstilosTexto.cuerpo,
            color = t.textoPrincipal,
            textAlign = TextAlign.Center
        )
        Text(
            "Mira cuánto te queda después de pagar lo que debes.",
            style = EstilosTexto.etiqueta.copy(fontWeight = FontWeight.Normal),
            color = t.sobreLuz,
            textAlign = TextAlign.Center
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewPortada() {
    GastosTheme {
        RaizApp { PasoBienvenida("Empezar", {}, {}, centrado = true) { Portada() } }
    }
}
