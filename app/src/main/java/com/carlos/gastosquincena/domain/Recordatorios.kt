package com.carlos.gastosquincena.domain

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** Cuándo avisar de los pagos. Apagados hasta que el usuario los active y dé permiso. */
data class Recordatorios(
    val activos: Boolean = false,
    /** Hora del día, de 0 a 23. */
    val hora: Int = 9,
    val diasAntes: Int = 1
)

/** Un pago vencido se avisa unos días y ya: después solo sería ruido, y sigue visible en Inicio. */
private const val DIAS_DE_AVISO_VENCIDO = 3L

/** Pagos sin pagar que toca avisar [hoy], del más urgente al menos. */
fun pagosPorAvisar(pagos: List<PagoPendiente>, hoy: LocalDate, diasAntes: Int): List<PagoPendiente> =
    pagos.filter { !it.pagado && ChronoUnit.DAYS.between(hoy, it.vence) in -DIAS_DE_AVISO_VENCIDO..diasAntes.toLong() }
        .sortedBy { it.vence }

/** Tiempo desde [ahora] hasta la próxima vez que sean las [hora] en punto. */
fun esperaHasta(hora: Int, ahora: LocalDateTime): Duration {
    val deHoy = ahora.toLocalDate().atTime(hora, 0)
    return Duration.between(ahora, if (deHoy.isAfter(ahora)) deHoy else deHoy.plusDays(1))
}

/** Ej.: "vence hoy", "vence mañana", "vence en 3 días", "venció ayer", "venció hace 2 días". */
fun textoVencimiento(vence: LocalDate, hoy: LocalDate): String =
    when (val dias = ChronoUnit.DAYS.between(hoy, vence)) {
        0L -> "vence hoy"
        1L -> "vence mañana"
        -1L -> "venció ayer"
        else -> if (dias > 0) "vence en $dias días" else "venció hace ${-dias} días"
    }
