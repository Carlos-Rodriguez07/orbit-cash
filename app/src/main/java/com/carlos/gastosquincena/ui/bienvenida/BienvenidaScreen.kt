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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.carlos.gastosquincena.R
import com.carlos.gastosquincena.ui.components.BotonPrincipal
import com.carlos.gastosquincena.ui.components.RaizApp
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
                "Continuar",
                onContinuar = vm::continuar,
                onSaltar = vm::saltarPeriodo,
                continuarHabilitado = !estado.guardando && estado.periodo.tipo != null
            ) {
                TituloPaso("Tus días de pago")
                CamposPeriodo(estado.periodo, vm::cambiarPeriodo)
            }
        }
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
