package kinox.orbitcash.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Colores de la app (DISENO.md §2). Las pantallas solo leen colores desde [LocalTokens]. */
@Immutable
data class TokensColor(
    val esOscuro: Boolean,
    val fondo: Color,
    val superficiePlana: Color,
    /** Lo que queda por encima del contenido: la barra de secciones, los diálogos y los avisos. */
    val superficieElevada: Color,
    val bordePlano: Color,
    /** Borde de lo que se puede tocar o escribir: campos, diálogos y la barra. */
    val bordeFuerte: Color,
    /** Relleno de lo que va directo sobre la luz. */
    val pastilla: Color,
    /** Parte vacía de una barra de progreso. */
    val pista: Color,
    val vidrioRelleno: Color,
    val sombra: Color,
    val velo: Float,
    val textoPrincipal: Color,
    val textoSecundario: Color,
    val divisor: Color,
    /** Lima para texto, íconos y bordes. En claro es verde bosque: el lima no se lee sobre blanco. */
    val acento: Color,
    /** Lima de los rellenos: botones, día elegido, interruptores. */
    val acentoRelleno: Color,
    val sobreAcento: Color,
    /** Fondo de una opción elegida. */
    val seleccion: Color,
    /** Pasos completados de la bienvenida. */
    val avance: Color,
    /** Barras de metas y categorías. */
    val grafica: Color,
    /** Solo para errores y borrar: los montos y los vencimientos van en color neutro. */
    val alerta: Color,
    val sobreAlerta: Color,
    val icono: Color,
    /** Luz de arriba en todas las pantallas y el color que toma si el dinero no alcanza. */
    val luz: Color,
    val luzFalta: Color,
    val sobreLuz: Color
)

private val Lima = Color(0xFFB8FF2E)
private val LimaClaro = Color(0xFFDCFF8A)
private val LimaProfundo = Color(0xFF7ED600)
private val OlivaNegro = Color(0xFF1A2206)
private val Negro = Color(0xFF0A0B08)

val TokensClaros = TokensColor(
    esOscuro = false,
    fondo = Color(0xFFF6F8EF),
    superficiePlana = Color.White,
    superficieElevada = Color.White,
    bordePlano = Color(0xFFDEE3D2),
    bordeFuerte = Color(0xFFDEE3D2),
    pastilla = Color.White,
    pista = Color(0xFFDEE3D2),
    vidrioRelleno = Color(0xFFF6F8EF).copy(alpha = 0.60f),
    sombra = OlivaNegro.copy(alpha = 0.14f),
    velo = 0.45f,
    textoPrincipal = Negro,
    textoSecundario = Color(0xFF565C4A),
    divisor = Color(0xFFDEE3D2),
    acento = Color(0xFF3F6B00),
    acentoRelleno = Lima,
    sobreAcento = Negro,
    seleccion = Color(0xFFECFBCB),
    avance = LimaProfundo,
    grafica = Color(0xFF5B45B8),
    alerta = Color(0xFFB3261E),
    sobreAlerta = Color.White,
    icono = Color(0xFF565C4A),
    luz = LimaClaro.copy(alpha = 0.70f),
    luzFalta = Color(0xFFFFD3CB).copy(alpha = 0.70f),
    sobreLuz = Color(0xFF565C4A)
)

val TokensOscuros = TokensColor(
    esOscuro = true,
    fondo = Negro,
    superficiePlana = Color(0xFF14160F),
    superficieElevada = Color(0xFF1E2118),
    bordePlano = Color(0xFF2C3121),
    bordeFuerte = Color(0xFF2C3121),
    pastilla = Color(0xFF1E2118),
    pista = Color(0xFF2C3121),
    // Oscuro y no blanco: sobre la luz, un velo blanco le quita contraste al texto de la barra.
    vidrioRelleno = Negro.copy(alpha = 0.45f),
    sombra = Color.Black.copy(alpha = 0.40f),
    velo = 0.62f,
    textoPrincipal = Color.White,
    textoSecundario = Color(0xFFB4B9A8),
    divisor = Color(0xFF2C3121),
    acento = Lima,
    acentoRelleno = Lima,
    sobreAcento = Negro,
    seleccion = Color(0xFF222B10),
    avance = Lima,
    grafica = Color(0xFFB7A5FF),
    alerta = Color(0xFFFF7A66),
    sobreAlerta = Negro,
    icono = Color(0xFFDEE3D2),
    luz = OlivaNegro,
    luzFalta = Color(0xFF3E1610),
    sobreLuz = Color(0xFFB4B9A8)
)

val LocalTokens = staticCompositionLocalOf { TokensOscuros }

/** Fondo en degradado y el color de lo que va encima. */
@Immutable
data class ColoresTarjeta(val arriba: Color, val abajo: Color, val texto: Color)

/** Iguales en ambos modos. */
object Degradados {
    /** Un pago por hacer, sin importar cuándo vence. */
    val PorPagar = ColoresTarjeta(LimaClaro, Lima, OlivaNegro)

    /** Lo que aparece al deslizar una fila para borrarla. */
    val Borrar = ColoresTarjeta(Color(0xFFFF9D8D), Color(0xFFFF7A66), Color(0xFF3F0C0C))
}

/** Los colores del logo y de la entrada, que no cambian con el modo. */
object ColoresMarca {
    val lima = Lima
    val limaClaro = LimaClaro
    val limaProfundo = LimaProfundo
    val olivaNegro = OlivaNegro
    val negro = Negro
}
