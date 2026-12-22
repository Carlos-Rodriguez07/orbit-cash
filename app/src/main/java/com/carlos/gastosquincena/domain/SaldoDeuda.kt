package com.carlos.gastosquincena.domain

import com.carlos.gastosquincena.data.entity.Deuda

/**
 * La deuda después de pagar [centavos]. El saldo no baja de 0 y, al llegar a 0, queda saldada.
 * Una deuda archivada sigue archivada: pasa al deshacer el borrado de uno de sus pagos.
 */
fun Deuda.conPago(centavos: Long): Deuda {
    val nuevoSaldo = (saldoCentavos - centavos).coerceAtLeast(0)
    return copy(saldoCentavos = nuevoSaldo, activa = activa && nuevoSaldo > 0)
}

/**
 * La deuda después de quitar un pago de [centavos]: el saldo vuelve a subir. Si estaba saldada se
 * reactiva; si el usuario la archivó con saldo pendiente, sigue archivada.
 */
fun Deuda.sinPago(centavos: Long): Deuda = copy(
    saldoCentavos = saldoCentavos + centavos,
    activa = activa || saldoCentavos == 0L
)
