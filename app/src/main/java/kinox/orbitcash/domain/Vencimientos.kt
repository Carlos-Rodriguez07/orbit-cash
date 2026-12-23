package kinox.orbitcash.domain

import kinox.orbitcash.data.entity.Frecuencia
import java.time.LocalDate
import java.time.YearMonth

/**
 * Fechas en que vence un pago dentro del periodo, según el calendario. Puede haber más de una: un
 * pago quincenal vence dos veces si los días de cobro dejan un periodo largo.
 *
 * MENSUAL vence el [dia] de cada mes; QUINCENAL, ese día (1 a 15) y 15 días después.
 */
fun vencimientosEn(periodo: Periodo, frecuencia: Frecuencia, dia: Int): List<LocalDate> {
    val dias = when (frecuencia) {
        Frecuencia.MENSUAL -> listOf(dia)
        Frecuencia.QUINCENAL -> dia.coerceIn(1, 15).let { listOf(it, it + 15) }
    }
    val ultimoMes = YearMonth.from(periodo.fin)
    return generateSequence(YearMonth.from(periodo.inicio)) { it.plusMonths(1) }
        .takeWhile { it <= ultimoMes }
        .flatMap { mes -> dias.map { mes.dia(it) } }
        .filter { periodo.contiene(it) }
        .toList()
}

/** La próxima vez que toca el [dia] del mes, contando desde [desde] inclusive. */
fun proximaFecha(dia: Int, desde: LocalDate): LocalDate {
    val esteMes = YearMonth.from(desde).dia(dia)
    return if (esteMes.isBefore(desde)) YearMonth.from(desde).plusMonths(1).dia(dia) else esteMes
}
