package com.carlos.gastosquincena.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable

/** Devuelve la función que pide permiso para notificar; antes de Android 13 no hace falta pedirlo. */
@Composable
fun rememberPedirPermisoAvisos(alResponder: (concedido: Boolean) -> Unit): () -> Unit {
    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission(), alResponder)
    return {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pedir.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            alResponder(true)
        }
    }
}
