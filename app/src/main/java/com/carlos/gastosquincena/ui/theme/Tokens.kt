package com.carlos.gastosquincena.ui.theme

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
    fondo = Color(0xFFF2F3F7),
    resplandor1 = Color(0xFFB9A7FF).copy(alpha = 0.35f),
    resplandor2 = Color(0xFF9EE7F5).copy(alpha = 0.35f),
    superficiePlana = Color.White,
    bordePlano = negro(0.06f),
    vidrioRelleno = blanco(0.60f),
    vidrioBordeArriba = blanco(0.90f),
    vidrioBordeAbajo = blanco(0.40f),
    vidrioBrillo = blanco(0.10f),
    sombra = Color(0xFF1B1F3B).copy(alpha = 0.10f),
    velo = 0.40f,
    textoPrincipal = Color(0xFF111318),
    textoSecundario = Color(0xFF5B6070),
    divisor = negro(0.06f),
    // Estos cuatro son más oscuros que en DISENO.md §2 (#5B5BF0, #12A150, #E5484D, #D97706):
    // con aquellos valores no se alcanza el contraste 4.5:1 que exige §8.
    acento = Color(0xFF4A4ADB),
    sobreAcento = Color.White,
    ingreso = Color(0xFF0E7D3E),
    gasto = Color(0xFFC33D42),
    pendiente = Color(0xFFA45A05)
)

val TokensOscuros = TokensColor(
    esOscuro = true,
    fondo = Color(0xFF0A0B10),
    resplandor1 = Color(0xFF7C4DFF).copy(alpha = 0.18f),
    resplandor2 = Color(0xFF00B8D9).copy(alpha = 0.14f),
    superficiePlana = Color(0xFF15171F),
    bordePlano = blanco(0.06f),
    vidrioRelleno = blanco(0.08f),
    vidrioBordeArriba = blanco(0.22f),
    vidrioBordeAbajo = blanco(0.06f),
    vidrioBrillo = blanco(0.05f),
    sombra = negro(0.40f),
    velo = 0.60f,
    textoPrincipal = blanco(0.95f),
    textoSecundario = blanco(0.62f),
    divisor = blanco(0.07f),
    acento = Color(0xFF8C8CFF),
    // DISENO.md §5 pide texto blanco, pero sobre este acento da 2.9:1 y §8 exige 4.5:1.
    sobreAcento = Color(0xFF0A0B10),
    ingreso = Color(0xFF5CF2B0),
    // Más claro que en DISENO.md §2 (#FF7A85), que sobre el vidrio solo llega a 4.2:1.
    gasto = Color(0xFFFF8F99),
    pendiente = Color(0xFFFFB547)
)

val LocalTokens = staticCompositionLocalOf { TokensOscuros }

/** Color del círculo de cada categoría; es el mismo en ambos modos. */
object ColoresCategoria {
    val Vivienda = Color(0xFF5B8DEF)
    val Comida = Color(0xFFF59E0B)
    val Transporte = Color(0xFF10B981)
    val Servicios = Color(0xFF06B6D4)
    val Deudas = Color(0xFFEF4444)
    val Educacion = Color(0xFF8B5CF6)
    val Entretenimiento = Color(0xFFEC4899)
    val Otros = Color(0xFF94A3B8)
    val Salario = Color(0xFF22C55E)
    val OtrosIngresos = Color(0xFF14B8A6)
}
