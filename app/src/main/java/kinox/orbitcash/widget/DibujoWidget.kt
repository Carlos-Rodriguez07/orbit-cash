package kinox.orbitcash.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.annotation.FontRes
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withClip
import kinox.orbitcash.R
import kinox.orbitcash.ui.theme.ColoresMarca
import kotlin.math.min

private const val BLANCO = 0xFFFFFFFF.toInt()
private const val ALTO_MAXIMO = 84f
private const val ALFA_REFLEJO = 0.10f

/**
 * Dibuja el widget completo como imagen: Android no carga las fuentes de la app en los textos de un
 * widget, y así la letra es Manrope. Siempre es de cristal oscuro, para que el blanco se lea en cualquier fondo.
 *
 * [coloresFondo] son los del fondo de pantalla; vacío deja un cristal translúcido, y null no pinta el
 * fondo porque ya lo desenfoca el teléfono.
 */
internal fun dibujarWidget(
    context: Context,
    textos: TextosWidget,
    coloresFondo: List<Int>?,
    anchoDp: Int,
    altoDp: Int
): Bitmap {
    val densidad = context.resources.displayMetrics.density
    val ancho = anchoDp * densidad
    // Sin fondo propio, la imagen ocupa lo mismo que el vidrio del teléfono.
    val alto = (if (coloresFondo == null) altoDp.toFloat() else min(altoDp.toFloat(), ALTO_MAXIMO)) * densidad
    val imagen = createBitmap(ancho.toInt(), alto.toInt())
    val lienzo = Canvas(imagen)
    val pildora = RectF(0f, 0f, ancho, alto)
    val radio = min(ancho, alto) / 2

    if (coloresFondo != null) {
        lienzo.withClip(Path().apply { addRoundRect(pildora, radio, radio, Path.Direction.CW) }) {
            pintarFondo(pildora, coloresFondo)
        }
    }
    lienzo.pintarBorde(pildora, radio, densidad)

    val boton = alto * 0.62f
    val margen = (alto - boton) / 2
    lienzo.pintarBoton(ancho - margen - boton / 2, alto / 2, boton)

    val inicio = alto * 0.30f
    lienzo.pintarTextos(context, textos, inicio, ancho - margen - boton - inicio - alto * 0.08f, alto)
    return imagen
}

/** Manchas suaves con los colores del fondo de pantalla: se ve como si estuviera desenfocado detrás. */
private fun Canvas.pintarFondo(area: RectF, colores: List<Int>) {
    val negro = ColoresMarca.negro.toArgb()
    val pincel = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
    if (colores.isEmpty()) {
        drawColor(ColorUtils.setAlphaComponent(negro, 163))
    } else {
        drawColor(opaco(colores[0]))
        fun mancha(color: Int, x: Float, y: Float) {
            pincel.shader = RadialGradient(
                area.width() * x, area.height() * y, area.width() * 0.6f,
                opaco(color), ColorUtils.setAlphaComponent(color, 0), Shader.TileMode.CLAMP
            )
            drawRect(area, pincel)
        }
        colores.getOrNull(1)?.let { mancha(it, 0.10f, 1f) }
        colores.getOrNull(2)?.let { mancha(it, 0.80f, 0f) }
        drawColor(ColorUtils.setAlphaComponent(negro, (veloPara(colores) * 255).toInt()))
    }
    pincel.shader = LinearGradient(
        0f, 0f, 0f, area.height() * 0.6f,
        ColorUtils.setAlphaComponent(BLANCO, (ALFA_REFLEJO * 255).toInt()), ColorUtils.setAlphaComponent(BLANCO, 0),
        Shader.TileMode.CLAMP
    )
    drawRect(area, pincel)
}

private fun opaco(color: Int) = ColorUtils.setAlphaComponent(color, 255)

/** Borde de luz, más fuerte arriba. */
private fun Canvas.pintarBorde(area: RectF, radio: Float, densidad: Float) {
    val borde = RectF(area).apply { inset(densidad / 2, densidad / 2) }
    drawRoundRect(borde, radio, radio, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = densidad
        shader = LinearGradient(
            0f, 0f, 0f, area.height(),
            ColorUtils.setAlphaComponent(BLANCO, 110), ColorUtils.setAlphaComponent(BLANCO, 40), Shader.TileMode.CLAMP
        )
    })
}

private fun Canvas.pintarBoton(x: Float, y: Float, diametro: Float) {
    drawCircle(x, y, diametro / 2, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ColoresMarca.lima.toArgb() })
    val brazo = diametro * 0.17f
    val trazo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ColoresMarca.negro.toArgb()
        style = Paint.Style.STROKE
        strokeWidth = diametro * 0.055f
        strokeCap = Paint.Cap.ROUND
    }
    drawLine(x - brazo, y, x + brazo, y, trazo)
    drawLine(x, y - brazo, x, y + brazo, trazo)
}

private fun Canvas.pintarTextos(context: Context, textos: TextosWidget, x: Float, ancho: Float, alto: Float) {
    val etiqueta = pincelTexto(context, R.font.manrope_medium, alto * 0.165f)
    val monto = pincelTexto(context, R.font.manrope_extrabold, alto * 0.29f)
    // Un monto largo se achica hasta caber, en vez de cortarse.
    val medido = monto.measureText(textos.monto)
    if (medido > ancho) monto.textSize *= ancho / medido
    drawText(textos.etiqueta, x, alto * 0.39f, etiqueta)
    drawText(textos.monto, x, alto * 0.70f, monto)
}

private fun pincelTexto(context: Context, @FontRes fuente: Int, tamano: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    typeface = ResourcesCompat.getFont(context, fuente)
    textSize = tamano
    color = BLANCO
}

/** Cuánto hay que oscurecer los colores para que el texto blanco se lea (4.5:1) incluso sobre el más claro. */
internal fun veloPara(colores: List<Int>): Float {
    var velo = 0.45f
    while (velo < 0.80f && colores.any { contrasteConBlanco(it, velo) < 4.5 }) velo += 0.05f
    return velo
}

/** Contraste del blanco sobre [color] ya oscurecido con el velo y aclarado por el reflejo. */
internal fun contrasteConBlanco(color: Int, velo: Float): Double {
    fun canal(desplazamiento: Int): Double {
        val oscurecido = (color shr desplazamiento and 0xFF) / 255.0 * (1 - velo) + 0.04 * velo
        val visto = oscurecido * (1 - ALFA_REFLEJO) + ALFA_REFLEJO
        return if (visto <= 0.04045) visto / 12.92 else Math.pow((visto + 0.055) / 1.055, 2.4)
    }
    return 1.05 / (0.2126 * canal(16) + 0.7152 * canal(8) + 0.0722 * canal(0) + 0.05)
}
