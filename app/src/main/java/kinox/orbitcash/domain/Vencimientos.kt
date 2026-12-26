package kinox.orbitcash.domain

import java.time.LocalDate
import java.time.YearMonth

/** El [dia] de ese mes; si el mes no lo tiene (el 31 de febrero), el último. */
fun YearMonth.dia(dia: Int): LocalDate = atDay(dia.coerceIn(1, lengthOfMonth()))

/** La próxima vez que toca el [dia] del mes, contando desde [desde] inclusive. */
fun proximaFecha(dia: Int, desde: LocalDate): LocalDate {
    val esteMes = YearMonth.from(desde).dia(dia)
    return if (esteMes.isBefore(desde)) YearMonth.from(desde).plusMonths(1).dia(dia) else esteMes
}
