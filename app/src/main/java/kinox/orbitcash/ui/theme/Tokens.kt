package kinox.orbitcash.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Colores de la app (DISENO.md §2). Las pantallas solo leen colores desde [LocalTokens]. */
@Immutable
data class TokensColor(
    val esOscuro: Boolean,
    val fondo: Color,
    val resplandor1: Color,
    val resplandor2: Color,
    val superficiePlana: Color,
    val bordePlano: Color,
    val vidrioRelleno: Color,
    val vidrioBordeArriba: Color,
    val vidrioBordeAbajo: Color,
    val vidrioBrillo: Color,
    val sombra: Color,
    val velo: Float,
    val textoPrincipal: Color,
    val textoSecundario: Color,
    val divisor: Color,
    val acento: Color,
    val sobreAcento: Color,
    val ingreso: Color,
    val gasto: Color,
    val pendiente: Color
)

private fun blanco(alfa: Float) = Color.White.copy(alpha = alfa)
private fun negro(alfa: Float) = Color.Black.copy(alpha = alfa)

val TokensClaros = TokensColor(
    esOscuro = false,
    fondo = Color(0xFFF7F4EE),
    resplandor1 = Color(0xFFFE9F87).copy(alpha = 0.30f),
    resplandor2 = Color(0xFF70C1A4).copy(alpha = 0.30f),
    superficiePlana = Color.White,
    bordePlano = negro(0.06f),
    vidrioRelleno = blanco(0.60f),
    vidrioBordeArriba = blanco(0.90f),
    vidrioBordeAbajo = blanco(0.40f),
    vidrioBrillo = blanco(0.10f),
    sombra = Color(0xFF1E3029).copy(alpha = 0.10f),
    velo = 0.40f,
    textoPrincipal = Color(0xFF111816),
    textoSecundario = Color(0xFF55605C),
    divisor = negro(0.06f),
    // Jade, salvia, coral y arena de la paleta, oscurecidos: tal cual no se leen sobre fondo claro.
    acento = Color(0xFF1B6650),
    sobreAcento = Color.White,
    ingreso = Color(0xFF2B6B40),
    gasto = Color(0xFFA83236),
    pendiente = Color(0xFF7D4E10)
)

val TokensOscuros = TokensColor(
    esOscuro = true,
    fondo = Color(0xFF0A100F),
    resplandor1 = Color(0xFFFE9F87).copy(alpha = 0.12f),
    resplandor2 = Color(0xFF70C1A4).copy(alpha = 0.13f),
    superficiePlana = Color(0xFF141C1A),
    bordePlano = blanco(0.06f),
    vidrioRelleno = blanco(0.08f),
    vidrioBordeArriba = blanco(0.22f),
    vidrioBordeAbajo = blanco(0.06f),
    vidrioBrillo = blanco(0.05f),
    sombra = negro(0.40f),
    velo = 0.60f,
    textoPrincipal = blanco(0.95f),
    textoSecundario = blanco(0.65f),
    divisor = blanco(0.07f),
    acento = Color(0xFF70C1A4),
    // Texto oscuro: el blanco no se lee sobre este jade.
    sobreAcento = Color(0xFF0A100F),
    // Entre la salvia y el jade: la salvia sola se ve gris en un monto.
    ingreso = Color(0xFF8FD6AC),
    // Un poco más claro que el coral de la paleta (#FA7877), que sobre el vidrio no se lee bien.
    gasto = Color(0xFFFF9190),
    pendiente = Color(0xFFF5D3A2)
)

val LocalTokens = staticCompositionLocalOf { TokensOscuros }

/** Color del círculo de cada categoría; es el mismo en ambos modos. */
object ColoresCategoria {
    val Vivienda = Color(0xFF7FA9D6)
    val Comida = Color(0xFFEDB565)
    val Transporte = Color(0xFF4FAE8E)
    val Servicios = Color(0xFF62B5BF)
    val Deudas = Color(0xFFFA7877)
    val Educacion = Color(0xFFA795D0)
    val Entretenimiento = Color(0xFFE58AA5)
    val Otros = Color(0xFF97A5A0)
    val Salario = Color(0xFF8DBB7C)
    val OtrosIngresos = Color(0xFF70C1A4)
}
