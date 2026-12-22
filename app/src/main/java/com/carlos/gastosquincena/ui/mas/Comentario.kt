package com.carlos.gastosquincena.ui.mas

import android.content.Context
import android.content.Intent
import android.os.Build

fun versionDeLaApp(context: Context): String =
    context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()

/** Lo justo para entender un problema; nada de los datos del usuario. */
internal fun textoComentario(version: String, android: String, telefono: String) =
    "Comentario sobre OrbitCash:\n\n\n\n—\nVersión $version · Android $android · $telefono"

/** Abre el menú de compartir: el usuario elige por dónde mandarlo y ve todo antes de enviarlo. */
fun enviarComentario(context: Context) {
    val texto = textoComentario(versionDeLaApp(context), Build.VERSION.RELEASE, "${Build.MANUFACTURER} ${Build.MODEL}")
    context.startActivity(
        Intent.createChooser(
            Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_SUBJECT, "Comentario sobre OrbitCash")
                .putExtra(Intent.EXTRA_TEXT, texto),
            "Enviar comentario"
        )
    )
}
