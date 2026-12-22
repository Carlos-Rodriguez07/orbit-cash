package com.carlos.gastosquincena.ui.bienvenida

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.carlos.gastosquincena.R
import com.carlos.gastosquincena.domain.Dinero
import com.carlos.gastosquincena.ui.components.BotonPrincipal
import com.carlos.gastosquincena.ui.components.CampoMonto
import com.carlos.gastosquincena.ui.components.CampoTexto
import com.carlos.gastosquincena.ui.components.ChipSeleccion
import com.carlos.gastosquincena.ui.components.FilaInterruptor
import com.carlos.gastosquincena.ui.components.RaizApp
import com.carlos.gastosquincena.ui.components.TextoDetalle
import com.carlos.gastosquincena.ui.components.rememberPedirPermisoAvisos
import com.carlos.gastosquincena.ui.mas.CamposPeriodo
import com.carlos.gastosquincena.ui.theme.EstilosTexto
import com.carlos.gastosquincena.ui.theme.GastosTheme
import com.carlos.gastosquincena.ui.theme.LocalTokens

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
        when (paso) {
            Paso.PORTADA -> PasoBienvenida("Empezar", onContinuar = vm::continuar, onSaltar = vm::terminar) { Portada() }
            Paso.PERIODO -> PasoBienvenida(
                if (estado.repaso) "Listo" else "Continuar",
                onContinuar = vm::continuar,
                onSaltar = vm::saltarPeriodo,
                continuarHabilitado = !estado.guardando && estado.periodo.tipo != null
            ) {
                TituloPaso("Tus días de pago")
                CamposPeriodo(estado.periodo, vm::cambiarPeriodo)
            }
            Paso.INGRESO -> PasoBienvenida(
                "Continuar",
                onContinuar = vm::continuar,
                onSaltar = vm::saltarIngreso,
                continuarHabilitado = Dinero.aCentavos(estado.ingreso) != null
            ) {
                TituloPaso("¿Cuánto recibes normalmente?")
                TextoDetalle("Se anota como tu ingreso de ${estado.periodo.tipo?.este ?: "este periodo"}. Lo puedes cambiar después.")
                CampoMonto(estado.ingreso, vm::cambiarIngreso, "Ingreso")
            }
            Paso.PAGO_FIJO -> PasoBienvenida(
                "Terminar",
                onContinuar = vm::continuar,
                onSaltar = vm::saltarPagoFijo,
                continuarHabilitado = !estado.guardando && estado.pagoFijo.esValido
            ) {
                TituloPaso("Tu primer pago fijo")
                TextoDetalle("Algo que pagas todos los meses. Si prefieres, sáltalo y agrégalo después.")
                CamposPagoFijo(estado.pagoFijo, vm::cambiarPagoFijo)
            }
        }
    }
}

private val EjemplosDePago = listOf("Luz", "Agua", "Internet", "Alquiler")

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CamposPagoFijo(pago: PagoFijoInicial, onCambio: (PagoFijoInicial) -> Unit) {
    // Si no da permiso se deja apagado: un aviso que no llega es peor que ninguno.
    val pedirPermiso = rememberPedirPermisoAvisos { concedido -> onCambio(pago.copy(avisar = concedido)) }
    CampoTexto(pago.nombre, { onCambio(pago.copy(nombre = it)) }, "Nombre", placeholder = "Ej. Luz")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        EjemplosDePago.forEach { nombre ->
            ChipSeleccion(pago.nombre == nombre, { onCambio(pago.copy(nombre = nombre)) }, nombre)
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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

/** Un paso: "Saltar" arriba, el contenido en medio y el botón principal abajo. */
@Composable
internal fun PasoBienvenida(
    textoContinuar: String,
    onContinuar: () -> Unit,
    onSaltar: () -> Unit,
    continuarHabilitado: Boolean = true,
    contenido: @Composable ColumnScope.() -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        TextButton(onClick = onSaltar, modifier = Modifier.align(Alignment.End)) {
            Text("Saltar", style = EstilosTexto.boton, color = LocalTokens.current.textoSecundario)
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = contenido
        )
        BotonPrincipal(textoContinuar, onContinuar, Modifier.fillMaxWidth(), habilitado = continuarHabilitado)
    }
}

@Composable
internal fun Portada() {
    val t = LocalTokens.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Image(painterResource(R.drawable.ic_launcher_background), contentDescription = null, Modifier.logo())
            Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = null, Modifier.logo())
        }
        Text("OrbitCash", style = EstilosTexto.montoHero, color = t.textoPrincipal)
        Text(
            "Gestiona tu órbita de gastos",
            style = EstilosTexto.cuerpo,
            color = t.textoPrincipal,
            textAlign = TextAlign.Center
        )
        Text(
            "Mira cuánto te queda después de pagar lo que debes.",
            style = EstilosTexto.cuerpo,
            color = t.textoSecundario,
            textAlign = TextAlign.Center
        )
    }
}

private fun Modifier.logo() = size(144.dp).clip(CircleShape)

@PreviewLightDark
@Composable
private fun PreviewPortada() {
    GastosTheme {
        RaizApp { PasoBienvenida("Empezar", {}, {}) { Portada() } }
    }
}
