package com.carlos.gastosquincena.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.net.Uri
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** Copias de seguridad de la base de datos completa. */
class RespaldoRepository(private val context: Context, private val db: AppDatabase) {

    /**
     * Guarda una copia en el archivo que eligió el usuario. No se cancela al salir de la pantalla,
     * para no dejar el archivo a medias.
     */
    suspend fun exportar(destino: Uri) = withContext(Dispatchers.IO + NonCancellable) {
        val temporal = File.createTempFile("respaldo", ".db", context.cacheDir)
        try {
            copiarBase(temporal)
            val salida = context.contentResolver.openOutputStream(destino, "wt")
                ?: throw IOException("No se pudo abrir el archivo elegido")
            salida.use { temporal.inputStream().use { entrada -> entrada.copyTo(it) } }
        } finally {
            temporal.delete()
        }
    }

    /**
     * Comprueba que [archivo] sea una copia que esta app puede usar. Si es de una versión anterior,
     * queda actualizado; por eso debe ser un archivo temporal y no el original del usuario.
     */
    internal suspend fun revisar(archivo: File): RevisionRespaldo = withContext(Dispatchers.IO) {
        val encabezado = archivo.inputStream().use { entrada ->
            val bytes = ByteArray(BYTES_ENCABEZADO)
            var leidos = 0
            while (leidos < bytes.size) {
                val n = entrada.read(bytes, leidos, bytes.size - leidos)
                if (n < 0) break
                leidos += n
            }
            bytes.copyOf(leidos)
        }
        val resultado = revisarEncabezado(encabezado, AppDatabase.VERSION)
        if (resultado != RevisionRespaldo.VALIDO) return@withContext resultado

        if (!estaSana(archivo)) return@withContext RevisionRespaldo.INVALIDO

        val copia = AppDatabase.abrirCopia(context, archivo.path)
        try {
            copia.openHelper.writableDatabase
            RevisionRespaldo.VALIDO
        } catch (e: SQLiteException) {
            RevisionRespaldo.INVALIDO
        } catch (e: IllegalStateException) {
            // Room: las tablas no son las de esta app.
            RevisionRespaldo.INVALIDO
        } finally {
            copia.close()
        }
    }

    /**
     * Debe ir antes de abrir el archivo con Room: si está dañado, Android por defecto lo borra y crea
     * uno vacío en su lugar, que pasaría por una copia válida.
     */
    private fun estaSana(archivo: File): Boolean = try {
        SQLiteDatabase.openDatabase(archivo.path, null, SQLiteDatabase.OPEN_READWRITE) { /* no borrar */ }
            .use { it.isDatabaseIntegrityOk }
    } catch (e: SQLiteException) {
        false
    }

    /**
     * Room escribe primero en un archivo aparte (WAL): copiar solo el .db podría dejar fuera lo más
     * reciente. Se pasa todo al .db y se copia dentro de una transacción, para que nadie escriba
     * mientras tanto. Si algo se escribió entre ambos pasos, se intenta de nuevo.
     */
    internal suspend fun copiarBase(destino: File) {
        val sqlite = db.openHelper.writableDatabase
        val base = File(checkNotNull(sqlite.path))
        val wal = File(base.path + "-wal")
        repeat(INTENTOS) {
            sqlite.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
            val copiada = db.withTransaction {
                val completa = wal.length() == 0L
                if (completa) base.copyTo(destino, overwrite = true)
                completa
            }
            if (copiada) return
            delay(ESPERA_MS)
        }
        throw IOException("La base de datos está ocupada")
    }

    private companion object {
        const val INTENTOS = 5
        const val ESPERA_MS = 100L
    }
}
