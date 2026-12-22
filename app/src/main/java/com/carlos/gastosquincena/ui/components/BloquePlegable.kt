package com.carlos.gastosquincena.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.carlos.gastosquincena.ui.theme.EstilosTexto
import com.carlos.gastosquincena.ui.theme.LocalTokens

/** Tarjeta plana que muestra u oculta sus filas al tocar el título, ej. las deudas archivadas. */
@Composable
fun BloquePlegable(
    titulo: String,
    visible: Boolean,
    onAlternar: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val t = LocalTokens.current
    SuperficiePlana(Modifier.fillMaxWidth(), relleno = PaddingValues()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onAlternar)
                .heightIn(min = 56.dp)
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                titulo,
                style = EstilosTexto.cuerpo,
                color = t.textoPrincipal,
                modifier = Modifier.weight(1f)
            )
            Icon(
                if (visible) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                contentDescription = if (visible) "Ocultar" else "Mostrar",
                tint = t.textoSecundario
            )
        }
        if (visible) content()
    }
}

@PreviewLightDark
@Composable
private fun PreviewBloquePlegable() = VistaPrevia {
    BloquePlegable("Archivadas (1)", visible = true, onAlternar = {}) {
        DivisorFila()
        FilaLista(visualDeCategoria("Servicios"), "Internet", detalle = { TextoDetalle("Archivada") }) {
            ChipAccion("Reactivar", {})
        }
    }
}
