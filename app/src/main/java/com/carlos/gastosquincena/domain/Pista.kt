package com.carlos.gastosquincena.domain

/** Ayudas que salen una sola vez, cuando hacen falta, en lugar de un tutorial largo. */
enum class Pista(val texto: String) {
    PRIMER_GASTO("¡Listo! Así de rápido se registra un gasto."),
    PAGAR("Toca Pagar cuando ya hayas hecho el pago. Si te equivocas, toca Quitar."),
    DESLIZAR("Desliza un registro hacia la izquierda para borrarlo, o tócalo para editarlo.")
}

/** La que toca mostrar, de a una por vez. */
fun pistaPara(hayGastos: Boolean, hayPagosPorHacer: Boolean, vistas: Set<Pista>): Pista? = when {
    hayGastos && Pista.PRIMER_GASTO !in vistas -> Pista.PRIMER_GASTO
    hayPagosPorHacer && Pista.PAGAR !in vistas -> Pista.PAGAR
    hayGastos && Pista.DESLIZAR !in vistas -> Pista.DESLIZAR
    else -> null
}
