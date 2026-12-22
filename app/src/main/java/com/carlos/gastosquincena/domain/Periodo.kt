package com.carlos.gastosquincena.domain

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/**
 * Un periodo de pago. Empieza el día después de un pago y termina el día del siguiente: con los
 * pagos del 15 y del último día, la 1.ª quincena va del 1 al 15 y la 2.ª del 16 al último.
 * Estas son las fechas de calendario; las reales, con pagos adelantados, las da [CalendarioPeriodos].
 */
data class Periodo(
    val anio: Int,
    val mes: Int,
    val numero: Int,
    val tipo: TipoPeriodo = TipoPeriodo.Quincenal()
) {

    init {
        require(numero == 1 || numero == 2 && tipo is TipoPeriodo.Quincenal) {
            "La quincena debe ser 1 o 2, y el mes solo 1"
        }
    }

    val yearMonth: YearMonth get() = YearMonth.of(anio, mes)

    val inicio: LocalDate get() = anterior().fin.plusDays(1)

    val fin: LocalDate
        get() = when (tipo) {
            is TipoPeriodo.Quincenal -> yearMonth.dia(if (numero == 1) tipo.primerPago else tipo.segundoPago)
            // Lleva el nombre del mes en que caen casi todos sus días.
            is TipoPeriodo.Mensual ->
                yearMonth.plusMonths(if (tipo.diaPago < MITAD_DE_MES) 1 else 0).dia(tipo.diaPago)
        }

    fun contiene(fecha: LocalDate): Boolean = !fecha.isBefore(inicio) && !fecha.isAfter(fin)

    fun siguiente(): Periodo = when (tipo) {
        is TipoPeriodo.Quincenal -> if (numero == 1) copy(numero = 2) else enMes(yearMonth.plusMonths(1), 1)
        is TipoPeriodo.Mensual -> enMes(yearMonth.plusMonths(1), 1)
    }

    fun anterior(): Periodo = when (tipo) {
        is TipoPeriodo.Quincenal -> if (numero == 2) copy(numero = 1) else enMes(yearMonth.minusMonths(1), 2)
        is TipoPeriodo.Mensual -> enMes(yearMonth.minusMonths(1), 1)
    }

    private fun enMes(otro: YearMonth, numero: Int) = Periodo(otro.year, otro.monthValue, numero, tipo)

    /** Ej.: "1.ª quincena · noviembre 2026" o "Noviembre 2026". */
    fun etiqueta(locale: Locale = Locale("es")): String {
        val nombreMes = yearMonth.month.getDisplayName(TextStyle.FULL, locale)
        return when (tipo) {
            is TipoPeriodo.Quincenal -> "$numero.ª quincena · $nombreMes $anio"
            is TipoPeriodo.Mensual -> "${nombreMes.replaceFirstChar { it.uppercase(locale) }} $anio"
        }
    }

    companion object {
        private const val MITAD_DE_MES = 15

        fun de(fecha: LocalDate, tipo: TipoPeriodo = TipoPeriodo.Quincenal()): Periodo {
            var periodo = Periodo(fecha.year, fecha.monthValue, 1, tipo)
            while (fecha.isBefore(periodo.inicio)) periodo = periodo.anterior()
            while (fecha.isAfter(periodo.fin)) periodo = periodo.siguiente()
            return periodo
        }

        fun actual(): Periodo = de(LocalDate.now())

        /** Los periodos que se agrupan en un mes, en orden. */
        fun delMes(mes: YearMonth, tipo: TipoPeriodo): List<Periodo> {
            val primero = Periodo(mes.year, mes.monthValue, 1, tipo)
            return generateSequence(primero) { it.siguiente() }.takeWhile { it.yearMonth == mes }.toList()
        }
    }
}

/** Fecha de este mes para un día dado; si el mes es más corto (ej. día 31 en noviembre), usa el último día. */
fun YearMonth.dia(dia: Int): LocalDate = atDay(dia.coerceIn(1, lengthOfMonth()))
