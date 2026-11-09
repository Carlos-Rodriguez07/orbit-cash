package com.carlos.gastosquincena.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carlos.gastosquincena.ui.theme.EstilosTexto
import com.carlos.gastosquincena.ui.theme.LocalTokens

/** Alto de la barra sin contar la barra de navegación del sistema. */
val AltoBarraNavegacion = 72.dp

private val FormaBarra = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
private const val ALFA_INDICADOR = 0.15f

data class DestinoBarra(val ruta: String, val etiqueta: String, val icono: ImageVector)

/** Barra inferior de vidrio con las secciones principales. */
@Composable
fun BarraNavegacion(
    destinos: List<DestinoBarra>,
    seleccionada: String?,
    onSeleccionar: (DestinoBarra) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .materialVidrio(FormaBarra, conSombra = false)
            .navigationBarsPadding()
            .height(AltoBarraNavegacion)
            .padding(horizontal = 8.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        destinos.forEach { destino ->
            ItemBarra(
                destino = destino,
                seleccionado = destino.ruta == seleccionada,
                onClick = { onSeleccionar(destino) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ItemBarra(
    destino: DestinoBarra,
    seleccionado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = LocalTokens.current
    val color = if (seleccionado) t.acento else t.textoSecundario
    Column(
        modifier = modifier.selectable(selected = seleccionado, role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            Modifier
                .width(56.dp)
                .height(32.dp)
                .background(
                    if (seleccionado) t.acento.copy(alpha = ALFA_INDICADOR) else Color.Transparent,
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(destino.icono, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        }
        Text(
            destino.etiqueta,
            style = EstilosTexto.detalle.copy(fontSize = 12.sp),
            fontWeight = if (seleccionado) FontWeight.SemiBold else FontWeight.Normal,
            color = color
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewBarraNavegacion() = VistaPrevia {
    BarraNavegacion(
        destinos = listOf(
            DestinoBarra("inicio", "Inicio", Icons.Outlined.Home),
            DestinoBarra("deudas", "Deudas", Icons.Outlined.CreditCard),
            DestinoBarra("metas", "Metas", Icons.Outlined.Savings)
        ),
        seleccionada = "inicio",
        onSeleccionar = {}
    )
}
