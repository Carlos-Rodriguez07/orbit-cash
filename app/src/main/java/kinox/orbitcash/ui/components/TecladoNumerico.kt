package kinox.orbitcash.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kinox.orbitcash.domain.TecladoMonto
import kinox.orbitcash.ui.theme.EstilosTexto
import kinox.orbitcash.ui.theme.LocalTokens

private val FilasDeTeclas = listOf("123", "456", "789")
private val FormaTecla = RoundedCornerShape(16.dp)

/** Teclado grande para escribir un monto sin abrir el del sistema. */
@Composable
fun TecladoNumerico(onTecla: (Char) -> Unit, onBorrar: () -> Unit, modifier: Modifier = Modifier) {
    val t = LocalTokens.current
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FilasDeTeclas.forEach { fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                fila.forEach { digito -> TeclaTexto(digito, onTecla) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TeclaTexto(TecladoMonto.PUNTO, onTecla)
            TeclaTexto('0', onTecla)
            Tecla(onBorrar) {
                Icon(Icons.AutoMirrored.Outlined.Backspace, contentDescription = "Borrar", tint = t.textoPrincipal)
            }
        }
    }
}

@Composable
private fun RowScope.TeclaTexto(tecla: Char, onTecla: (Char) -> Unit) {
    Tecla(onClick = { onTecla(tecla) }) {
        Text(tecla.toString(), style = EstilosTexto.cuerpo.copy(fontSize = 24.sp, fontWeight = FontWeight.SemiBold), color = LocalTokens.current.textoPrincipal)
    }
}

@Composable
private fun RowScope.Tecla(onClick: () -> Unit, contenido: @Composable () -> Unit) {
    val vibracion = LocalHapticFeedback.current
    Box(
        Modifier
            .weight(1f)
            .height(52.dp)
            .clip(FormaTecla)
            .background(LocalTokens.current.superficiePlana)
            .border(1.dp, LocalTokens.current.bordePlano, FormaTecla)
            .clickable(role = Role.Button) {
                vibracion.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        contenido()
    }
}

@PreviewLightDark
@Composable
private fun PreviewTecladoNumerico() = VistaPrevia {
    TecladoNumerico({}, {})
}
