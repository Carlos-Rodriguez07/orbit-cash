package com.carlos.gastosquincena.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.carlos.gastosquincena.ui.theme.EstilosTexto
import com.carlos.gastosquincena.ui.theme.LocalTokens

/** Ajuste que se enciende o apaga tocando cualquier parte de la fila. */
@Composable
fun FilaInterruptor(titulo: String, detalle: String, activo: Boolean, onCambio: (Boolean) -> Unit) {
    val t = LocalTokens.current
    SuperficiePlana(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .toggleable(value = activo, role = Role.Switch, onValueChange = onCambio),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(titulo, style = EstilosTexto.cuerpo, color = t.textoPrincipal)
                TextoDetalle(detalle)
            }
            Switch(
                checked = activo,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(checkedTrackColor = t.acento, checkedThumbColor = t.sobreAcento)
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewFilaInterruptor() = VistaPrevia {
    FilaInterruptor("Avisarme de mis pagos", "Antes de que venzan.", activo = true, onCambio = {})
}
