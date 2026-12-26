package kinox.orbitcash.avisos

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import kinox.orbitcash.GastosApp
import kinox.orbitcash.data.GastosRepository
import kinox.orbitcash.domain.OrigenPago
import kinox.orbitcash.domain.PagoPendiente
import kinox.orbitcash.widget.WidgetDinero
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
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
                app.avisos.confirmarPago(etiqueta, pagar(app.repositorio, origen, refId, vence))
                // Con la app cerrada, el sistema puede detenerla antes de que el widget se entere solo.
                WidgetDinero.actualizar(app)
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

        /** Paga y devuelve lo que hay que decir. Si el dinero no alcanza no paga: eso se decide en la app. */
        suspend fun pagar(
            repo: GastosRepository,
            origen: OrigenPago,
            refId: Long,
            vence: LocalDate,
            hoy: LocalDate = LocalDate.now()
        ): String {
            val pago = repo.pagoPendiente(origen, refId, vence, hoy) ?: return "Este pago ya no está pendiente"
            if (repo.dineroDiario().first() < pago.montoCentavos) {
                return "No te alcanza para ${pago.nombre}. Revísalo en la app"
            }
            return if (repo.registrarPago(pago, hoy)) "${pago.nombre}: pago registrado" else "Este pago ya no está pendiente"
        }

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
