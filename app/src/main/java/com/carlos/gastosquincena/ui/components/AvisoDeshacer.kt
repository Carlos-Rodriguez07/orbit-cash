package com.carlos.gastosquincena.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.carlos.gastosquincena.ui.theme.EstilosTexto
import com.carlos.gastosquincena.ui.theme.LocalTokens

/** Aviso temporal con "Deshacer"; con [mensaje] null se oculta. Es plano porque la barra ya es vidrio. */
@Composable
fun AvisoDeshacer(mensaje: String?, onDeshacer: () -> Unit) {
    // Conserva el último texto para que no desaparezca durante la animación de salida.
    var ultimo by remember { mutableStateOf("") }
    if (mensaje != null) ultimo = mensaje
    AnimatedVisibility(
        visible = mensaje != null,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 }
    ) {
        SuperficiePlana(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            relleno = PaddingValues(start = 20.dp, end = 12.dp, top = 4.dp, bottom = 4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    ultimo,
                    style = EstilosTexto.cuerpo,
                    color = LocalTokens.current.textoPrincipal,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                )
                Spacer(Modifier.width(12.dp))
                ChipAccion("Deshacer", onDeshacer)
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewAvisoDeshacer() = VistaPrevia {
    AvisoDeshacer("Movimiento eliminado", {})
}
