package com.carlos.gastosquincena.domain

import com.carlos.gastosquincena.data.entity.MovimientoConCategoria
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class DiaDeActividad(val fecha: LocalDate, val movimientos: List<MovimientoConCategoria>)

/** Agrupa sin cambiar el orden en que llegan (del más reciente al más antiguo). */
fun List<MovimientoConCategoria>.porDia(): List<DiaDeActividad> =
    groupBy { it.movimiento.fecha }.map { (dia, items) -> DiaDeActividad(LocalDate.ofEpochDay(dia), items) }

private val formatoDia = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale("es"))

/** "Hoy", "Ayer" o "Lunes 14 de diciembre". */
fun tituloDelDia(fecha: LocalDate, hoy: LocalDate): String = when (fecha) {
    hoy -> "Hoy"
    hoy.minusDays(1) -> "Ayer"
    else -> fecha.format(formatoDia).replaceFirstChar { it.uppercase() }
}
