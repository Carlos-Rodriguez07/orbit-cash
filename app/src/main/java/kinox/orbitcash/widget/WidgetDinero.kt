package kinox.orbitcash.widget

import android.app.PendingIntent
import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.RemoteViews
import kinox.orbitcash.AtajoRegistrar
import kinox.orbitcash.GastosApp
import kinox.orbitcash.MainActivity
import kinox.orbitcash.R
import kinox.orbitcash.domain.Dinero
import kinox.orbitcash.ui.components.ocultarCifras
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Lo que dice el widget, igual que el monto de Inicio. */
data class TextosWidget(val etiqueta: String, val monto: String)

fun textosWidget(dineroCentavos: Long, ocultas: Boolean): TextosWidget {
    val monto = Dinero.formatear(abs(dineroCentavos))
    return TextosWidget(
        etiqueta = if (dineroCentavos < 0) "Te faltan" else "Tienes",
        monto = if (ocultas) ocultarCifras(monto) else monto
    )
}

/** Widget de la pantalla de inicio: el dinero de uso diario y un botón para registrar un gasto. */
class WidgetDinero : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        redibujar(context)
    }

    /** Al estirarlo cambia el tamaño de la imagen. */
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, opciones: Bundle) {
        redibujar(context)
    }

    private fun redibujar(context: Context) {
        val app = context.applicationContext as GastosApp
        val pendiente = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                actualizar(app)
            } finally {
                pendiente.finish()
            }
        }
    }

    companion object {

        private const val ANCHO_NORMAL = 160
        private const val ALTO_NORMAL = 78

        /** Lo informa la pantalla de inicio de Samsung cuando desenfoca lo que hay detrás de los widgets. */
        private const val SAMSUNG_DESENFOCA = "semIsWallpaperBlurSupported"

        /** Se redibuja con cada cambio del dinero, de las cifras ocultas o del fondo mientras la app siga viva. */
        suspend fun mantenerAlDia(app: GastosApp) =
            combine(textos(app), cambiosDeFondo(app)) { textos, _ -> textos }.collect { dibujar(app, it) }

        suspend fun actualizar(app: GastosApp) = dibujar(app, textos(app).first())

        private fun textos(app: GastosApp): Flow<TextosWidget> =
            combine(app.repositorio.dineroDiario(), app.preferencias.preferencias) { dinero, preferencias ->
                textosWidget(dinero, preferencias.cifrasOcultas)
            }.distinctUntilChanged()

        private fun dibujar(context: Context, textos: TextosWidget) {
            // null en los pocos dispositivos que no admiten widgets.
            val manager = AppWidgetManager.getInstance(context) ?: return
            val widgets = manager.getAppWidgetIds(ComponentName(context, WidgetDinero::class.java))
            if (widgets.isEmpty()) return
            val colores = coloresDelFondo(context)
            widgets.forEach { id ->
                // En vertical el widget mide el ancho mínimo y el alto máximo que informa el launcher.
                val opciones = manager.getAppWidgetOptions(id)
                val ancho = opciones.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).takeIf { it > 0 } ?: ANCHO_NORMAL
                val alto = opciones.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).takeIf { it > 0 } ?: ALTO_NORMAL
                val desenfocado = opciones.getBoolean(SAMSUNG_DESENFOCA)
                val vista = RemoteViews(context.packageName, R.layout.widget_dinero).apply {
                    setImageViewBitmap(R.id.widget_imagen, dibujarWidget(context, textos, colores.takeUnless { desenfocado }, ancho, alto))
                    setInt(android.R.id.background, "setBackgroundResource", if (desenfocado) R.drawable.widget_vidrio else 0)
                    setContentDescription(R.id.widget_abrir, "${textos.etiqueta} ${textos.monto}")
                    setOnClickPendingIntent(R.id.widget_abrir, abrir(context, intentApp(context)))
                    setOnClickPendingIntent(R.id.widget_registrar, abrir(context, AtajoRegistrar.intent(context)))
                }
                manager.updateAppWidget(id, vista)
            }
        }

        /** Los colores principales del fondo de pantalla. No necesita permisos; la imagen en sí, sí. */
        private fun coloresDelFondo(context: Context): List<Int> {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return emptyList()
            val colores = WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                ?: return emptyList()
            return listOfNotNull(colores.primaryColor, colores.secondaryColor, colores.tertiaryColor).map { it.toArgb() }
        }

        private fun cambiosDeFondo(context: Context): Flow<Unit> = callbackFlow {
            trySend(Unit)
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) {
                awaitClose()
            } else {
                val fondo = WallpaperManager.getInstance(context)
                val oyente = WallpaperManager.OnColorsChangedListener { _, _ -> trySend(Unit) }
                fondo.addOnColorsChangedListener(oyente, Handler(Looper.getMainLooper()))
                awaitClose { fondo.removeOnColorsChangedListener(oyente) }
            }
        }

        /** El mismo intent del ícono: si la app ya estaba abierta, vuelve a donde se dejó. */
        private fun intentApp(context: Context) = Intent(context, MainActivity::class.java)
            .setAction(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        private fun abrir(context: Context, intent: Intent): PendingIntent = PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }
}
