package com.carlos.gastosquincena.avisos

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.carlos.gastosquincena.GastosApp
import com.carlos.gastosquincena.domain.OrigenPago
import com.carlos.gastosquincena.domain.PagoPendiente
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Botón "Pagar" de la notificación: registra el pago sin abrir la app. */
class PagarDesdeAviso : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val origen = OrigenPago.entries.find { it.name == intent.getStringExtra(ORIGEN) } ?: return
        val etiqueta = intent.getStringExtra(ETIQUETA) ?: return
        val refId = intent.getLongExtra(REF_ID, 0)
        val vence = LocalDate.ofEpochDay(intent.getLongExtra(VENCE, 0))
        val app = context.applicationContext as GastosApp
        val pendiente = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val pagado = app.repositorio.pagarSiPendiente(origen, refId, vence)
                app.avisos.confirmarPago(
                    etiqueta, if (pagado != null) "${pagado.nombre}: pago registrado" else "Este pago ya no está pendiente"
                )
            } finally {
                pendiente.finish()
            }
        }
    }

    companion object {
        private const val ORIGEN = "origen"
        private const val REF_ID = "ref_id"
        private const val VENCE = "vence"
        private const val ETIQUETA = "etiqueta"

        fun intent(context: Context, pago: PagoPendiente, etiqueta: String): PendingIntent =
            PendingIntent.getBroadcast(
                context, 0,
                Intent(context, PagarDesdeAviso::class.java)
                    // Los extras no distinguen un PendingIntent de otro: sin esto todos pagarían lo mismo.
                    .setData(Uri.fromParts("pago", etiqueta, null))
                    .putExtra(ORIGEN, pago.origen.name)
                    .putExtra(REF_ID, pago.refId)
                    .putExtra(VENCE, pago.vence.toEpochDay())
                    .putExtra(ETIQUETA, etiqueta),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
    }
}
