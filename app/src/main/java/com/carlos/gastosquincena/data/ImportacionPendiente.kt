package com.carlos.gastosquincena.data

import java.io.File

/** Copia ya revisada que reemplazará a [base] la próxima vez que se abra la app. */
internal fun importacionPendiente(base: File) = File(base.path + "-importar")

/**
 * Llamar antes de abrir [base]. Primero se borran los archivos auxiliares, porque SQLite aplicaría
 * los cambios de la base anterior sobre la nueva. Si la app se cierra a la mitad, la copia sigue
 * pendiente y se termina en el siguiente arranque.
 */
internal fun aplicarImportacionPendiente(base: File) {
    val pendiente = importacionPendiente(base)
    if (!pendiente.exists()) return
    listOf("-wal", "-shm", "-journal").forEach { File(base.path + it).delete() }
    check(pendiente.renameTo(base)) { "No se pudo reemplazar la base de datos" }
}
