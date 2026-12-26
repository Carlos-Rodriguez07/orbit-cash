package kinox.orbitcash.domain

import kinox.orbitcash.data.entity.Deuda
import kinox.orbitcash.data.entity.Movimiento
import kinox.orbitcash.data.entity.Obligacion
import java.time.LocalDate
import java.time.YearMonth

/** A fin de mes se ven también los pagos de los primeros días del siguiente. */
private const val DIAS_A_LA_VISTA = 7L

/** Hasta qué vencimiento se muestra un pago como próximo: lo que queda del mes o los próximos días. */
fun finDeLaVista(hoy: LocalDate): LocalDate = maxOf(YearMonth.from(hoy).atEndOfMonth(), hoy.plusDays(DIAS_A_LA_VISTA))

/** Una deuda con los pagos que se le han hecho desde la app, del más antiguo al más reciente. */
data class DeudaEnCuotas(val deuda: Deuda, val hechos: List<Movimiento> = emptyList()) {
    val pagadas: Int get() = (deuda.pagadasAntes + hechos.size).coerceAtMost(deuda.meses)
    val terminada: Boolean get() = pagadas >= deuda.meses
    val totalCentavos: Long get() = deuda.cuotaCentavos * deuda.meses
    val faltanCentavos: Long get() = deuda.cuotaCentavos * (deuda.meses - pagadas)

    /** Hacia abajo: solo llega a 100 cuando ya no se debe nada. */
    val porcentaje: Int get() = pagadas * 100 / deuda.meses

    /** Todas las cuotas que se pagan desde la app. Los pagos hechos cubren las primeras, en orden. */
    fun pagos(): List<PagoPendiente> {
        val primerMes = YearMonth.from(LocalDate.ofEpochDay(deuda.inicio))
        return (0 until deuda.meses - deuda.pagadasAntes).map { i ->
            val hecho = hechos.getOrNull(i)
            PagoPendiente(
                origen = OrigenPago.DEUDA,
                refId = deuda.id,
                nombre = deuda.nombre,
                montoCentavos = hecho?.montoCentavos ?: deuda.cuotaCentavos,
                vence = primerMes.plusMonths(i.toLong()).dia(deuda.diaPago),
                movimientoId = hecho?.id,
                pagadoEl = hecho?.let { LocalDate.ofEpochDay(it.fecha) },
                cuota = deuda.pagadasAntes + i + 1,
                cuotas = deuda.meses
            )
        }
    }

    /** La siguiente cuota por pagar; null si ya se terminó. */
    val proxima: PagoPendiente? get() = pagos().firstOrNull { !it.pagado }
}

/**
 * Los vencimientos de un pago fijo, uno por mes y sin final, desde el mes anterior a [hoy].
 * Lo que quedó sin pagar antes ya no se muestra: casi siempre se pagó y no se anotó.
 */
fun Obligacion.pagos(hechos: List<Movimiento>, hoy: LocalDate): Sequence<PagoPendiente> {
    val porMes = hechos.associateBy { YearMonth.from(LocalDate.ofEpochDay(it.venceEl ?: it.fecha)) }
    return generateSequence(YearMonth.from(hoy).minusMonths(1)) { it.plusMonths(1) }.mapNotNull { mes ->
        val hecho = porMes[mes]
        val vence = mes.dia(diaVencimiento)
        if (hecho == null && vence.toEpochDay() < desde) return@mapNotNull null
        PagoPendiente(
            origen = OrigenPago.OBLIGACION,
            refId = id,
            nombre = nombre,
            montoCentavos = hecho?.montoCentavos ?: montoCentavos,
            vence = vence,
            movimientoId = hecho?.id,
            pagadoEl = hecho?.let { LocalDate.ofEpochDay(it.fecha) }
        )
    }
}

/** El siguiente vencimiento sin pagar de un pago fijo. */
fun Obligacion.proximoPago(hechos: List<Movimiento>, hoy: LocalDate): PagoPendiente =
    pagos(hechos, hoy).first { !it.pagado }

/** Lo que falta por pagar y ya está a la vista, más lo que se pagó este mes. */
fun pagosALaVista(
    obligaciones: List<Obligacion>,
    deudas: List<Deuda>,
    hechos: List<Movimiento>,
    hoy: LocalDate
): List<PagoPendiente> {
    val hasta = finDeLaVista(hoy)
    val mes = YearMonth.from(hoy)
    val deObligacion = hechos.filter { it.obligacionId != null }.groupBy { it.obligacionId }
    val deDeuda = hechos.filter { it.deudaId != null }.groupBy { it.deudaId }
    val fijos = obligaciones.flatMap { o ->
        o.pagos(deObligacion[o.id].orEmpty(), hoy).takeWhile { YearMonth.from(it.vence) <= YearMonth.from(hasta) }.toList()
    }
    val cuotas = deudas.flatMap { DeudaEnCuotas(it, deDeuda[it.id].orEmpty()).pagos() }
    return (fijos + cuotas)
        .filter { pago ->
            val pagadoEl = pago.pagadoEl
            if (pagadoEl == null) !pago.vence.isAfter(hasta)
            else YearMonth.from(pagadoEl) == mes || YearMonth.from(pago.vence) == mes
        }
        .porUrgencia()
}

/**
 * La deuda con otro día de pago. El siguiente vencimiento se queda en su mes, salvo que con el día
 * nuevo ya hubiera pasado: cambiar el día no debe dejarla vencida.
 */
fun DeudaEnCuotas.conDiaDePago(dia: Int, hoy: LocalDate): Deuda {
    val antes = proxima?.vence
    val nueva = deuda.copy(diaPago = dia)
    if (dia == deuda.diaPago || antes == null) return nueva
    val despues = YearMonth.from(antes).dia(dia)
    if (antes.isBefore(hoy) || !despues.isBefore(hoy)) return nueva
    return nueva.copy(inicio = YearMonth.from(LocalDate.ofEpochDay(deuda.inicio)).plusMonths(1).dia(dia).toEpochDay())
}
