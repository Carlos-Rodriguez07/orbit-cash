package kinox.orbitcash.domain

import java.time.LocalDate

/** Lo que entró y salió en un rango de fechas. */
data class Totales(
    val ingresosCentavos: Long,
    val gastosCentavos: Long
) {
    val balanceCentavos: Long get() = ingresosCentavos - gastosCentavos
}

enum class OrigenPago { OBLIGACION, DEUDA }

/** Un vencimiento de un pago fijo o una cuota de una deuda, pagado o por pagar. */
data class PagoPendiente(
    val origen: OrigenPago,
    val refId: Long,
    val nombre: String,
    val montoCentavos: Long,
    val vence: LocalDate,
    /** El gasto con que se pagó; null si sigue pendiente. */
    val movimientoId: Long? = null,
    val pagadoEl: LocalDate? = null,
    /** Solo en las deudas: qué cuota es, desde 1, y de cuántas. */
    val cuota: Int = 0,
    val cuotas: Int = 0,
    val categoriaNombre: String? = null,
    val categoriaIcono: String? = null
) {
    val pagado: Boolean get() = movimientoId != null
}
