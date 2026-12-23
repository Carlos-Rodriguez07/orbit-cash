package kinox.orbitcash.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kinox.orbitcash.domain.Dinero
import kinox.orbitcash.ui.theme.EstilosTexto
import kinox.orbitcash.ui.theme.LocalTokens

private const val ALFA_CENTAVOS = 0.72f

/** El monto con el que abre una pantalla, directo sobre la luz, entre una etiqueta y su explicación. */
@Composable
fun MontoGrande(etiqueta: String, centavos: Long, detalle: String, modifier: Modifier = Modifier) {
    val t = LocalTokens.current
    val monto = Dinero.formatear(centavos)
    var medido by remember { mutableStateOf<TextLayoutResult?>(null) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(etiqueta, style = EstilosTexto.etiqueta, color = t.sobreLuz)
        BasicText(
            if (LocalCifrasOcultas.current) AnnotatedString(ocultarCifras(monto)) else conCentavosSuaves(monto),
            modifier = Modifier.conConteo(
                t.textoPrincipal, { medido }, colorCentavos = t.sobreLuz.copy(alpha = ALFA_CENTAVOS)
            ),
            onTextLayout = { medido = it },
            style = EstilosTexto.montoGrande.copy(color = t.textoPrincipal),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = 50.sp)
        )
        TextoDetalle(detalle, color = t.sobreLuz)
    }
}

/** "$423.00" con ".00" más claro, para que la cifra se lea de un vistazo. */
@Composable
private fun conCentavosSuaves(monto: String): AnnotatedString {
    val suave = LocalTokens.current.sobreLuz.copy(alpha = ALFA_CENTAVOS)
    val punto = monto.lastIndexOf('.')
    return buildAnnotatedString {
        append(monto.take(punto))
        withStyle(SpanStyle(color = suave)) { append(monto.drop(punto)) }
    }
}

@PreviewLightDark
@Composable
private fun PreviewMontoGrande() = VistaPrevia {
    MontoGrande("Debes en total", 205_000, "$105.00 al mes en pagos mínimos")
}
