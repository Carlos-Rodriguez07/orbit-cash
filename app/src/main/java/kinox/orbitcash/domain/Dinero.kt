package kinox.orbitcash.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

/** Utilidades para convertir entre texto y centavos. Toda la app maneja dinero en centavos (Long). */
object Dinero {

    /** 125050 -> "$1,250.50" ; -500 -> "-$5.00" */
    fun formatear(centavos: Long): String {
        val signo = if (centavos < 0) "-" else ""
        val valor = BigDecimal.valueOf(kotlin.math.abs(centavos)).movePointLeft(2)
        return signo + "$" + String.format(Locale.US, "%,.2f", valor)
    }

    /** Sin los centavos cuando son cero, para frases cortas: 3500 -> "$35" */
    fun formatearCorto(centavos: Long): String = formatear(centavos).removeSuffix(".00")

    /** Texto para precargar un campo editable: 125050 -> "1250.50" */
    fun aTextoEditable(centavos: Long): String =
        BigDecimal.valueOf(centavos).movePointLeft(2).toPlainString()

    /**
     * Convierte lo que escribe el usuario a centavos.
     * Acepta "12", "12.5", "12.50" y "1,250.50". Devuelve null si no es un monto válido y positivo.
     */
    fun aCentavos(texto: String): Long? {
        val limpio = texto.trim().replace(",", "").replace("$", "")
        val valor = limpio.toBigDecimalOrNull() ?: return null
        if (valor.signum() <= 0) return null
        return try {
            valor.setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValueExact()
        } catch (e: ArithmeticException) {
            null
        }
    }
}
