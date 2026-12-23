package kinox.orbitcash.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kinox.orbitcash.R

val Manrope = FontFamily(
    Font(R.font.manrope_regular, FontWeight.Normal),
    Font(R.font.manrope_medium, FontWeight.Medium),
    Font(R.font.manrope_semibold, FontWeight.SemiBold),
    Font(R.font.manrope_extrabold, FontWeight.ExtraBold)
)

private const val NUMEROS_TABULARES = "tnum"

/** Estilos de DISENO.md §3. El color lo pone cada uso con los tokens. */
object EstilosTexto {
    val montoHero = TextStyle(
        fontFamily = Manrope,
        fontSize = 40.sp,
        fontWeight = FontWeight.ExtraBold,
        fontFeatureSettings = NUMEROS_TABULARES
    )
    /** El monto con el que abre cada pantalla. */
    val montoGrande = montoHero.copy(fontSize = 50.sp, letterSpacing = (-1).sp)
    val tituloPantalla = TextStyle(fontFamily = Manrope, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
    val tituloSeccion = TextStyle(fontFamily = Manrope, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    val tituloDialogo = TextStyle(fontFamily = Manrope, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
    /** Frase corta encima de un monto grande. */
    val etiqueta = TextStyle(fontFamily = Manrope, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    val cuerpo = TextStyle(fontFamily = Manrope, fontSize = 16.sp, fontWeight = FontWeight.Medium)
    val detalle = TextStyle(fontFamily = Manrope, fontSize = 13.sp, fontWeight = FontWeight.Normal)
    val montoLista = TextStyle(
        fontFamily = Manrope,
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = NUMEROS_TABULARES
    )
    val montoFila = montoLista.copy(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
    val boton = TextStyle(fontFamily = Manrope, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
}

/** Manrope también en los componentes Material que siguen en uso. */
val TipografiaMaterial: Typography = Typography().run {
    fun TextStyle.conManrope() = copy(fontFamily = Manrope)
    copy(
        displayLarge = displayLarge.conManrope(),
        displayMedium = displayMedium.conManrope(),
        displaySmall = displaySmall.conManrope(),
        headlineLarge = headlineLarge.conManrope(),
        headlineMedium = headlineMedium.conManrope(),
        headlineSmall = headlineSmall.conManrope(),
        titleLarge = titleLarge.conManrope(),
        titleMedium = titleMedium.conManrope(),
        titleSmall = titleSmall.conManrope(),
        bodyLarge = bodyLarge.conManrope(),
        bodyMedium = bodyMedium.conManrope(),
        bodySmall = bodySmall.conManrope(),
        labelLarge = labelLarge.conManrope(),
        labelMedium = labelMedium.conManrope(),
        labelSmall = labelSmall.conManrope()
    )
}
