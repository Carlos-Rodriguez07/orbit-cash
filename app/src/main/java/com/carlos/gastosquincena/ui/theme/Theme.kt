package com.carlos.gastosquincena.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

private fun esquemaDe(t: TokensColor): ColorScheme {
    val base = if (t.esOscuro) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = t.acento,
        onPrimary = t.sobreAcento,
        secondary = t.acento,
        tertiary = t.acento,
        background = t.fondo,
        onBackground = t.textoPrincipal,
        surface = t.superficiePlana,
        onSurface = t.textoPrincipal,
        onSurfaceVariant = t.textoSecundario,
        surfaceContainerHigh = t.superficiePlana,
        surfaceContainerHighest = t.superficiePlana,
        error = t.gasto
    )
}

/** Sigue el modo del sistema, sin color dinámico. */
@Composable
fun GastosTheme(oscuro: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val tokens = if (oscuro) TokensOscuros else TokensClaros
    CompositionLocalProvider(LocalTokens provides tokens) {
        MaterialTheme(
            colorScheme = esquemaDe(tokens),
            typography = TipografiaMaterial,
            content = content
        )
    }
}
