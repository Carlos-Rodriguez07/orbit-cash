package com.carlos.gastosquincena.domain

import java.time.LocalDate

data class ResumenQuincena(
    val ingresosCentavos: Long,
    val gastosCentavos: Long
) {
    val balanceCentavos: Long get() = ingresosCentavos - gastosCentavos
}

enum class OrigenPago { OBLIGACION, DEUDA }

/** Un pago que vence dentro de la quincena (una obligación fija o la cuota de una deuda). */
data class PagoPendiente(
    val origen: OrigenPago,
    val refId: Long,
    val nombre: String,
    val montoCentavos: Long,
    val vence: LocalDate,
    val pagado: Boolean,
    val categoriaNombre: String? = null,
    val categoriaIcono: String? = null
) {
    /**
     * Fecha del gasto que registra este pago: siempre dentro de la quincena en que vence, para
     * que descuente de esa quincena y quede marcado como pagado en ella.
     */
    /** Primer día en que se puede pagar: una quincena no inicia hasta que llega su fecha. */
    val disponibleDesde: LocalDate get() = Quincena.de(vence).inicio

    fun sePuedePagar(hoy: LocalDate): Boolean = !hoy.isBefore(disponibleDesde)

    fun fechaDeRegistro(hoy: LocalDate): LocalDate =
        if (Quincena.de(vence).contiene(hoy)) hoy else vence
}
