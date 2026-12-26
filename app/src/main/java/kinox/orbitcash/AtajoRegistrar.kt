package kinox.orbitcash

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat

/** Atajo que sale al mantener presionado el ícono de la app. */
object AtajoRegistrar {

    private const val ID = "registrar_gasto"
    private const val ACCION = "kinox.orbitcash.REGISTRAR_GASTO"

    /** Se crea por código y no en XML porque ahí habría que fijar el id de la app, que cambia en pruebas. */
    fun publicar(context: Context) {
        ShortcutManagerCompat.pushDynamicShortcut(
            context,
            ShortcutInfoCompat.Builder(context, ID)
                .setShortLabel("Registrar gasto")
                .setIcon(IconCompat.createWithResource(context, R.drawable.ic_atajo_registrar))
                .setIntent(intent(context))
                .build()
        )
    }

    /** Abre la app directo en el registro. Si ya estaba abierta, usa esa misma pantalla y no otra encima. */
    fun intent(context: Context): Intent = Intent(context, MainActivity::class.java)
        .setAction(ACCION)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)

    fun esAtajo(intent: Intent?): Boolean = intent?.action == ACCION
}
