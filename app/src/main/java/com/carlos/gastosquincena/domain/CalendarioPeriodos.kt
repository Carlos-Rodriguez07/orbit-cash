package com.carlos.gastosquincena.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Fechas reales de cada periodo. Empieza cuando llega el pago:
 * - Normalmente el día después del día de pago ([Periodo.inicio]).
 * - Si el día de pago cae en sábado, domingo o 15 de septiembre, en
 *   El Salvador se paga el día hábil anterior y la quincena siguiente empieza ese día.
 * - Un adelanto manual (cuando te pagan antes por otro motivo) manda sobre la regla automática.
 *
 * Los vencimientos de obligaciones y deudas siguen usando las fechas de calendario de [Periodo].
 */
class CalendarioPeriodos(
    adelantos: Map<Periodo, LocalDate> = emptyMap(),
    val tipo: TipoPeriodo = TipoPeriodo.Quincenal()
) {

    // Un adelanto fuera de su ventana dejaría una quincena vacía o al revés: se ignora.
    private val adelantos = adelantos.filter { (q, fecha) -> adelantoPermitido(q, fecha) }

    fun inicio(q: Periodo): LocalDate = adelantos[q] ?: inicioAutomatico(q)

    fun fin(q: Periodo): LocalDate = inicio(q.siguiente()).minusDays(1)

    fun contiene(q: Periodo, fecha: LocalDate): Boolean =
        !fecha.isBefore(inicio(q)) && !fecha.isAfter(fin(q))

    /** Quincena a la que pertenece una fecha, contando los adelantos. */
    fun de(fecha: LocalDate): Periodo {
        val nominal = Periodo.de(fecha, tipo)
        return when {
            !fecha.isBefore(inicio(nominal.siguiente())) -> nominal.siguiente()
            fecha.isBefore(inicio(nominal)) -> nominal.anterior()
            else -> nominal
        }
    }

    fun tieneAdelantoManual(q: Periodo): Boolean = q in adelantos

    /** Ej.: "13–30 nov" o, si cruza de mes, "29 ene – 15 feb". */
    fun rango(q: Periodo, locale: Locale = Locale("es")): String {
        val desde = inicio(q)
        val hasta = fin(q)
        fun mes(f: LocalDate) = f.format(DateTimeFormatter.ofPattern("MMM", locale)).trimEnd('.')
        return if (desde.month == hasta.month) {
            "${desde.dayOfMonth}–${hasta.dayOfMonth} ${mes(hasta)}"
        } else {
            "${desde.dayOfMonth} ${mes(desde)} – ${hasta.dayOfMonth} ${mes(hasta)}"
        }
    }

    companion object {
        /** Cuántos días antes de su fecha de calendario se puede adelantar una quincena a mano. */
        const val DIAS_MAXIMOS_ADELANTO = 5L

        /**
         * Un adelanto manual solo vale en los días previos al pago: hasta [DIAS_MAXIMOS_ADELANTO]
         * antes del inicio de calendario y nunca después de él.
         */
        fun adelantoPermitido(q: Periodo, fecha: LocalDate): Boolean =
            !fecha.isAfter(q.inicio) && !fecha.isBefore(q.inicio.minusDays(DIAS_MAXIMOS_ADELANTO))

        /** Inicio según la regla automática, sin adelantos manuales. */
        fun inicioAutomatico(q: Periodo): LocalDate {
            val diaDePago = q.inicio.minusDays(1)
            val diaHabil = diaHabilHastaEl(diaDePago)
            return if (diaHabil == diaDePago) q.inicio else diaHabil
        }

        /** Fin de semana o 15 de septiembre (Día de la Independencia). */
        fun esDiaInhabil(fecha: LocalDate): Boolean =
            fecha.dayOfWeek == DayOfWeek.SATURDAY ||
                fecha.dayOfWeek == DayOfWeek.SUNDAY ||
                (fecha.month == Month.SEPTEMBER && fecha.dayOfMonth == 15)

        private fun diaHabilHastaEl(fecha: LocalDate): LocalDate {
            var dia = fecha
            while (esDiaInhabil(dia)) dia = dia.minusDays(1)
            return dia
        }
    }
}
