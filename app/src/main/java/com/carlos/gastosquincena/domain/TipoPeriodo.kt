package com.carlos.gastosquincena.domain

/** Día de pago que significa "el último día del mes", tenga los días que tenga. */
const val ULTIMO_DIA = 31

/** Cada cuánto cobra el usuario y qué días. Cambiarlo solo reagrupa los datos, no los modifica. */
sealed interface TipoPeriodo {

    /** Cómo se le dice a un periodo en la interfaz: "quincena". */
    val nombre: String

    /** Con su demostrativo: "esta quincena". */
    val este: String

    /** Dos pagos al mes. Por defecto el 15 y el último día. */
    data class Quincenal(val primerPago: Int = 15, val segundoPago: Int = ULTIMO_DIA) : TipoPeriodo {
        init {
            require(diasValidos(primerPago, segundoPago)) { "Días de pago no válidos: $primerPago y $segundoPago" }
        }

        override val nombre get() = "quincena"
        override val este get() = "esta quincena"
    }

    /** Un pago al mes. Por defecto el último día, así el periodo es el mes del calendario. */
    data class Mensual(val diaPago: Int = ULTIMO_DIA) : TipoPeriodo {
        init {
            require(diaValido(diaPago)) { "Día de pago no válido: $diaPago" }
        }

        override val nombre get() = "mes"
        override val este get() = "este mes"
    }

    companion object {
        /** Con menos días entre pagos, un pago adelantado podría dejar vacía una quincena. */
        const val DIAS_MINIMOS_ENTRE_PAGOS = 8
        private const val MES_MAS_CORTO = 28

        /**
         * Del 28 en adelante se toma como el último día: febrero no tiene más, y dos pagos fijos de
         * meses distintos caerían en el mismo periodo.
         */
        fun normalizarDia(dia: Int): Int = if (dia >= MES_MAS_CORTO) ULTIMO_DIA else dia

        fun diaValido(dia: Int): Boolean = dia in 1 until MES_MAS_CORTO || dia == ULTIMO_DIA

        fun diasValidos(primero: Int, segundo: Int): Boolean =
            diaValido(primero) && diaValido(segundo) &&
                segundo - primero >= DIAS_MINIMOS_ENTRE_PAGOS &&
                primero + MES_MAS_CORTO - segundo.coerceAtMost(MES_MAS_CORTO) >= DIAS_MINIMOS_ENTRE_PAGOS
    }
}
