package com.carlos.gastosquincena.domain

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/**
 * Una quincena del mes: la 1.ª va del día 1 al 15 y la 2.ª del 16 al último día.
 * Estas son las fechas de calendario; las reales, con pagos adelantados, las da [CalendarioQuincenas].
 */
data class Quincena(val anio: Int, val mes: Int, val numero: Int) {

    init {
        require(numero == 1 || numero == 2) { "La quincena debe ser 1 o 2" }
    }

    val yearMonth: YearMonth get() = YearMonth.of(anio, mes)

    val inicio: LocalDate
        get() = if (numero == 1) yearMonth.atDay(1) else yearMonth.atDay(16)

    val fin: LocalDate
        get() = if (numero == 1) yearMonth.atDay(15) else yearMonth.atEndOfMonth()

    fun contiene(fecha: LocalDate): Boolean = !fecha.isBefore(inicio) && !fecha.isAfter(fin)

    /** Fecha de este mes para un día dado; si el mes es más corto (ej. día 31 en noviembre), usa el último día. */
    fun fechaDelMes(dia: Int): LocalDate =
        yearMonth.atDay(dia.coerceIn(1, yearMonth.lengthOfMonth()))

    fun siguiente(): Quincena =
        if (numero == 1) copy(numero = 2)
        else yearMonth.plusMonths(1).let { Quincena(it.year, it.monthValue, 1) }

    fun anterior(): Quincena =
        if (numero == 2) copy(numero = 1)
        else yearMonth.minusMonths(1).let { Quincena(it.year, it.monthValue, 2) }

    /** Ej.: "1.ª quincena · noviembre 2026" */
    fun etiqueta(locale: Locale = Locale("es")): String {
        val nombreMes = yearMonth.month.getDisplayName(TextStyle.FULL, locale)
        return "$numero.ª quincena · $nombreMes $anio"
    }

    /** Ej.: "1–15 nov" */
    fun rango(locale: Locale = Locale("es")): String {
        val mesCorto = yearMonth.month.getDisplayName(TextStyle.SHORT, locale).trimEnd('.')
        return "${inicio.dayOfMonth}–${fin.dayOfMonth} $mesCorto"
    }

    companion object {
        fun de(fecha: LocalDate): Quincena =
            Quincena(fecha.year, fecha.monthValue, if (fecha.dayOfMonth <= 15) 1 else 2)

        fun actual(): Quincena = de(LocalDate.now())
    }
}
