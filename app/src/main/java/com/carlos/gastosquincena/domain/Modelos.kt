package com.carlos.gastosquincena.domain

import java.time.LocalDate

data class ResumenQuincena(
    val ingresosCentavos: Long,
    val gastosCentavos: Long
) {
    val balanceCentavos: Long get() = ingresosCentavos - gastosCentavos
}

enum class OrigenPago { OBLIGACION, DEUDA }

/**
 * Un pago que vence dentro de la quincena (una obligación fija o la cuota de una deuda).
 * [inicioQuincena] y [finQuincena] son las fechas reales de esa quincena (ver [CalendarioQuincenas]).
 */
data class PagoPendiente(
    val origen: OrigenPago,
    val refId: Long,
    val nombre: String,
    val montoCentavos: Long,
    val vence: LocalDate,
    val pagado: Boolean,
    val inicioQuincena: LocalDate,
    val finQuincena: LocalDate,
    val categoriaNombre: String? = null,
    val categoriaIcono: String? = null
) {
    /** Primer día en que se puede pagar: una quincena no inicia hasta que llega su fecha. */
    val disponibleDesde: LocalDate get() = inicioQuincena

    fun sePuedePagar(hoy: LocalDate): Boolean = !hoy.isBefore(disponibleDesde)

    /**
     * Fecha del gasto que registra este pago: siempre dentro de la quincena del pago, para que
     * descuente de ella y quede marcado como pagado ahí. Hoy si cae dentro; si no, el vencimiento
     * ajustado a las fechas de la quincena (puede vencer el 14 y la quincena haber cerrado el 12).
     */
    fun fechaDeRegistro(hoy: LocalDate): LocalDate = when {
        // Defensa: con un rango al revés no hay fecha válida dentro de la quincena.
        finQuincena.isBefore(inicioQuincena) -> hoy
        !hoy.isBefore(inicioQuincena) && !hoy.isAfter(finQuincena) -> hoy
        else -> vence.coerceIn(inicioQuincena, finQuincena)
    }
}
