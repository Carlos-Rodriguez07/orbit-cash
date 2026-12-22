package com.carlos.gastosquincena.avisos

import android.content.Context
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationManagerCompat
import com.carlos.gastosquincena.domain.PagoPendiente

/** Notificaciones de pagos próximos y vencidos. */
class AvisosDePago(context: Context) {

    private val notificaciones = NotificationManagerCompat.from(context)

    /** false si falta el permiso (Android 13+) o si el usuario las apagó en los ajustes del teléfono. */
    fun permitidos(): Boolean = notificaciones.areNotificationsEnabled()

    /** Repetirlo no cambia nada: el usuario manda sobre el sonido y la importancia del canal. */
    fun crearCanal() = notificaciones.createNotificationChannel(
        NotificationChannelCompat.Builder(CANAL, NotificationManagerCompat.IMPORTANCE_DEFAULT)
            .setName("Pagos por vencer")
            .setDescription("Avisos de pagos fijos y deudas próximos a vencer o vencidos")
            .build()
    )

    fun mostrar(pagos: List<PagoPendiente>) {
        if (!permitidos()) return
    }

    private companion object {
        const val CANAL = "pagos"
    }
}
