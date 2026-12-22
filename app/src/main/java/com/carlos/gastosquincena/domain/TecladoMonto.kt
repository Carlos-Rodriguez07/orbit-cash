package com.carlos.gastosquincena.domain

/** Lo que escribe el teclado numérico del registro rápido. */
object TecladoMonto {

    const val PUNTO = '.'
    private const val MAX_ENTEROS = 7
    private const val MAX_DECIMALES = 2

    /** Agrega un dígito o el punto. Si no cabe o no tiene sentido, deja el texto igual. */
    fun agregar(actual: String, tecla: Char): String {
        val decimales = actual.substringAfter(PUNTO, missingDelimiterValue = "")
        val tienePunto = PUNTO in actual
        return when {
            tecla == PUNTO -> if (tienePunto) actual else actual.ifEmpty { "0" } + PUNTO
            tecla !in '0'..'9' -> actual
            tienePunto -> if (decimales.length < MAX_DECIMALES) actual + tecla else actual
            actual == "0" -> tecla.toString()
            actual.length < MAX_ENTEROS -> actual + tecla
            else -> actual
        }
    }

    fun borrar(actual: String): String = actual.dropLast(1)
}
