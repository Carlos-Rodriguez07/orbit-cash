package kinox.orbitcash.domain

import java.time.LocalDate

/** Con cuántos días de anticipación un pago ya se considera próximo. */
const val DIAS_PRONTO = 3L

enum class Urgencia { VENCIDO, PRONTO, CON_TIEMPO, PAGADO }

fun PagoPendiente.urgencia(hoy: LocalDate): Urgencia = when {
    pagado -> Urgencia.PAGADO
    vence.isBefore(hoy) -> Urgencia.VENCIDO
    !vence.isAfter(hoy.plusDays(DIAS_PRONTO)) -> Urgencia.PRONTO
    else -> Urgencia.CON_TIEMPO
}

/** Lo que falta por pagar primero, empezando por lo que vence antes; lo pagado queda al final. */
fun List<PagoPendiente>.porUrgencia(): List<PagoPendiente> =
    sortedWith(compareBy<PagoPendiente> { it.pagado }.thenBy { it.vence }.thenBy { it.nombre })
