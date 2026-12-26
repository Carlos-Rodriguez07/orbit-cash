package kinox.orbitcash.avisos

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import kinox.orbitcash.MainActivity
import kinox.orbitcash.R
import kinox.orbitcash.domain.Dinero
import kinox.orbitcash.domain.PagoPendiente
import kinox.orbitcash.domain.textoVencimiento
import java.time.LocalDate

/** Notificaciones de pagos próximos y vencidos. */
class AvisosDePago(private val context: Context) {

    private val notificaciones = NotificationManagerCompat.from(context)

    /** false si falta el permiso (Android 13+) o si el usuario las apagó en los ajustes del teléfono. */
    fun permitidos(): Boolean = notificaciones.areNotificationsEnabled()

    /** Repetirlo no cambia nada: el usuario manda sobre el sonido y la importancia del canal. */
    fun crearCanal() = notificaciones.createNotificationChannel(
        NotificationChannelCompat.Builder(CANAL, NotificationManagerCompat.IMPORTANCE_DEFAULT)
            .setName("Pagos por vencer")
            .setDescription("Avisos de pagos fijos y cuotas próximos a vencer o vencidos")
            .build()
    )

    /** Un aviso por pago. Volver a avisar del mismo reemplaza el anterior. */
    @SuppressLint("MissingPermission") // permitidos() ya lo comprueba
    fun mostrar(pagos: List<PagoPendiente>, hoy: LocalDate = LocalDate.now()) {
        if (!permitidos()) return
        pagos.forEach { pago ->
            val aviso = base()
                .setContentTitle("${pago.nombre} ${textoVencimiento(pago.vence, hoy)}")
                .setContentText(
                    Dinero.formatear(pago.montoCentavos) +
                        if (pago.cuotas > 0) " · cuota ${pago.cuota} de ${pago.cuotas}" else ""
                )
                .setContentIntent(abrirApp())
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .addAction(0, "Pagar", PagarDesdeAviso.intent(context, pago, etiqueta(pago)))
            notificaciones.notify(etiqueta(pago), ID, aviso.build())
        }
    }

    /** Cambia el aviso por una confirmación que se quita sola. */
    @SuppressLint("MissingPermission")
    fun confirmarPago(etiqueta: String, mensaje: String) {
        if (!permitidos()) return
        notificaciones.notify(
            etiqueta, ID,
            base().setContentTitle(mensaje).setContentIntent(abrirApp()).setSilent(true)
                .setTimeoutAfter(MILIS_CONFIRMACION).build()
        )
    }

    /** Para cuando se paga desde la app. */
    fun quitar(pago: PagoPendiente) = notificaciones.cancel(etiqueta(pago), ID)

    private fun base() = NotificationCompat.Builder(context, CANAL)
        .setSmallIcon(R.drawable.ic_aviso)
        .setColor(COLOR)
        .setAutoCancel(true)
        // En la pantalla bloqueada no se ve de qué es el pago ni cuánto.
        .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)

    private fun abrirApp(): PendingIntent = PendingIntent.getActivity(
        context, 0,
        Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    private fun etiqueta(pago: PagoPendiente) = "${pago.origen}-${pago.refId}-${pago.vence}"

    private companion object {
        const val CANAL = "pagos"
        const val ID = 1
        const val MILIS_CONFIRMACION = 6_000L
        const val COLOR = 0xFF3F6B00.toInt()
    }
}
