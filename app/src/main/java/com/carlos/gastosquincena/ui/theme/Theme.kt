package com.carlos.gastosquincena.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val Verde = Color(0xFF1B6E4F)
private val VerdeClaro = Color(0xFF8BD6B4)

private val EsquemaClaro = lightColorScheme(primary = Verde, secondary = Color(0xFF4C6358))
private val EsquemaOscuro = darkColorScheme(primary = VerdeClaro, secondary = Color(0xFFB3CCBF))

/** Colores semánticos para montos (no dependen del tema dinámico). */
object ColoresMonto {
    val ingreso = Color(0xFF2E7D32)
    val gasto = Color(0xFFC62828)
}

@Composable
fun GastosTheme(
    oscuro: Boolean = isSystemInDarkTheme(),
    colorDinamico: Boolean = true,   // Android 12+: toma los colores del fondo de pantalla
    content: @Composable () -> Unit
) {
    val esquema = when {
        colorDinamico && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val ctx = LocalContext.current
            if (oscuro) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        }
        oscuro -> EsquemaOscuro
        else -> EsquemaClaro
    }
    MaterialTheme(colorScheme = esquema, content = content)
}
