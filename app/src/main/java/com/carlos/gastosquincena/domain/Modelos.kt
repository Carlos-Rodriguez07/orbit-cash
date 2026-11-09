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
    val pagado: Boolean
)
